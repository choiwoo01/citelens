package com.citelens.lens;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.citelens.support.AbstractIntegrationTest;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.sql.Timestamp;
import java.time.Instant;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@AutoConfigureMockMvc
class AuthorTrajectoryIntegrationTest extends AbstractIntegrationTest {
    static final WireMockServer WIREMOCK = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());

    static {
        WIREMOCK.start();
    }

    @DynamicPropertySource
    static void overrideGemini(DynamicPropertyRegistry registry) {
        registry.add("citelens.llm.gemini.base-url", WIREMOCK::baseUrl);
        registry.add("citelens.llm.gemini.api-key", () -> "dummy-gemini-key");
        registry.add("citelens.llm.gemini.lens-model", () -> "gemini-helium");
    }

    @AfterAll
    static void stopWireMock() {
        WIREMOCK.stop();
    }

    private final MockMvc mockMvc;
    private final JdbcClient jdbcClient;

    @Autowired
    AuthorTrajectoryIntegrationTest(MockMvc mockMvc, JdbcClient jdbcClient) {
        this.mockMvc = mockMvc;
        this.jdbcClient = jdbcClient;
    }

    @BeforeEach
    void resetState() {
        WIREMOCK.resetAll();
        jdbcClient.sql("TRUNCATE TABLE author_trajectories, paper_authors, authors, paper_lenses, papers RESTART IDENTITY CASCADE").update();
    }

    @Test
    void capsRepresentativePapersAtSixVerifiesQuotesCachesByFingerprintAndMarksStale() throws Exception {
        long authorId = insertAuthor("A123456", "Alice Researcher");
        long[] ids = new long[7];
        for (int i = 0; i < 7; i++) {
            ids[i] = insertPaper("Paper " + i, 2018 + i, 100 - i, "VERIFIED_HIGH");
            linkAuthor(ids[i], authorId, 1, true);
            insertLens(ids[i], "ABSTRACT_ONLY", Instant.parse("2026-12-0" + (i + 1) + "T00:00:00Z"),
                    "sec0_s01", "Verified quote for paper " + i + ".");
        }
        // Preprint must be ignored
        long preprint = insertPaper("Preprint Ignored", 2016, 9999, "PREPRINT");
        linkAuthor(preprint, authorId, 1, false);
        insertLens(preprint, "ABSTRACT_ONLY", Instant.parse("2026-12-01T00:00:00Z"), "sec0_s01", "Preprint quote.");

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/papers/{id}/authors", ids[0]))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authors[0].openAlexAuthorId").value("A123456"))
                .andExpect(jsonPath("$.authors[0].peerReviewedPaperCount").value(7))
                .andExpect(jsonPath("$.authors[0].analyzedPaperCount").value(7));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/authors/A123456/trajectory?allowEmpty=true"))
                .andExpect(status().isNoContent());

        stubGeminiTrajectory(ids[0], ids[1]);
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/authors/A123456/trajectory/jobs")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.papers.length()").value(6))
                .andExpect(jsonPath("$.papers[0].paperId").value(ids[0]))
                .andExpect(jsonPath("$.stale").value(false))
                .andExpect(jsonPath("$.omittedShiftCount").value(1))
                .andExpect(jsonPath("$.shifts[0].verificationStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.shifts[0].evidenceRefs[0].verbatimQuote").value("Verified quote for paper 0."))
                .andExpect(jsonPath("$.shifts[1].verificationStatus").value("OMITTED_UNVERIFIED"));

        // Fingerprint cache hit makes 0 extra LLM calls
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/authors/A123456/trajectory/jobs")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"forceRefresh\":false}"))
                .andExpect(status().isOk());
        WIREMOCK.verify(1, postRequestedFor(urlPathMatching("/models/.*:generateContent")));

        // Upgrade ids[0] lens -> GET returns stale=true
        insertLens(ids[0], "FULL_TEXT_VERIFIED", Instant.parse("2026-12-10T00:00:00Z"),
                "sec1_s01", "Upgraded full-text quote.");
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/authors/A123456/trajectory"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stale").value(true));
    }

    @Test
    void enforcesInvalidAuthorIdMissingAuthorInsufficientPapersAndLlmFault() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/authors/INVALID_ID/trajectory"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/authors/A999999/trajectory"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("AUTHOR_NOT_FOUND"));

        long authorId = insertAuthor("A222222", "Bob Researcher");
        long p1 = insertPaper("Only One Peer", 2021, 50, "PEER_REVIEWED");
        long pRetracted = insertPaper("Retracted Peer", 2022, 80, "RETRACTED");
        linkAuthor(p1, authorId, 1, true);
        linkAuthor(pRetracted, authorId, 1, true);
        insertLens(p1, "ABSTRACT_ONLY", Instant.parse("2026-12-01T00:00:00Z"), "sec0_s01", "Only valid quote.");
        insertLens(pRetracted, "ABSTRACT_ONLY", Instant.parse("2026-12-02T00:00:00Z"), "sec0_s01", "Retracted quote.");

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/authors/A222222/trajectory/jobs"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("UNPROCESSABLE_ENTITY"));

        // Add 2nd peer-reviewed analyzed paper then inject Gemini 500
        long p2 = insertPaper("Second Peer", 2023, 60, "PEER_REVIEWED");
        linkAuthor(p2, authorId, 1, true);
        insertLens(p2, "ABSTRACT_ONLY", Instant.parse("2026-12-03T00:00:00Z"), "sec0_s01", "Second valid quote.");
        WIREMOCK.stubFor(post(urlPathMatching("/models/.*:generateContent"))
                .willReturn(aResponse().withStatus(500)));
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/authors/A222222/trajectory/jobs"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.errorCode").value("EXTERNAL_LLM_ERROR"));
        Integer stored = jdbcClient.sql("SELECT COUNT(*) FROM author_trajectories").query(Integer.class).single();
        assertThat(stored).isZero();
    }

    private long insertAuthor(String oaId, String name) {
        return jdbcClient.sql("INSERT INTO authors (openalex_author_id, display_name) VALUES (?, ?) RETURNING id")
                .params(oaId, name).query(Long.class).single();
    }

    private long insertPaper(String title, int year, int citations, String reviewStatus) {
        return jdbcClient.sql(
                "INSERT INTO papers (title, published_year, citation_count, venue_tier, review_status) VALUES (?, ?, ?, 'TOP_CONF', ?) RETURNING id")
                .params(title, year, citations, reviewStatus).query(Long.class).single();
    }

    private void linkAuthor(long paperId, long authorId, int pos, boolean corr) {
        jdbcClient.sql("INSERT INTO paper_authors (paper_id, author_id, author_position, is_corresponding) VALUES (?, ?, ?, ?)")
                .params(paperId, authorId, pos, corr).update();
    }

    private void insertLens(long paperId, String mode, Instant createdAt, String sentenceId, String quote) {
        String axes = """
                {
                  "FRAMING": {"status":"VERIFIED","headline":"H","detail":"D","evidence":[{"sectionTitle":"Body","sentenceId":"%s","verbatimQuote":"%s","matchScore":1.0}]}
                }
                """.formatted(sentenceId, quote);
        jdbcClient.sql("""
                INSERT INTO paper_lenses (paper_id, source_mode, schema_version, prompt_version, axes_payload, verified_axis_count, model_name, created_at)
                VALUES (?, ?, 1, 'lens-v1.0', CAST(? AS jsonb), 1, 'gemini-helium', ?)
                """).params(paperId, mode, axes, Timestamp.from(createdAt)).update();
    }

    private void stubGeminiTrajectory(long p1, long p2) {
        String inner = """
                {
                  "overallEvolution": "초기 이론적 프레이밍에서 실용 시스템 최적화로 전환함.",
                  "shifts": [
                    {
                      "fromPaperId": %d,
                      "toPaperId": %d,
                      "axis": "FRAMING",
                      "shiftSummary": "문제 정의 확장",
                      "evidenceRefs": [{"paperId": %d, "sentenceId": "sec0_s01", "quote": "tampered quote"}]
                    },
                    {
                      "fromPaperId": %d,
                      "toPaperId": %d,
                      "axis": "LIMITATIONS",
                      "shiftSummary": "가짜 문장 ID",
                      "evidenceRefs": [{"paperId": %d, "sentenceId": "sec99_s99", "quote": "fake quote"}]
                    }
                  ]
                }
                """.formatted(p1, p2, p1, p1, p2, p2)
                .replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
        WIREMOCK.stubFor(post(urlPathMatching("/models/.*:generateContent"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"" + inner
                                + "\"}]}}],\"usageMetadata\":{\"promptTokenCount\":200,\"candidatesTokenCount\":90}}")));
    }
}
