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
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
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
    private final StringRedisTemplate redisTemplate;

    @Autowired
    AuthorTrajectoryIntegrationTest(MockMvc mockMvc, JdbcClient jdbcClient, StringRedisTemplate redisTemplate) {
        this.mockMvc = mockMvc;
        this.jdbcClient = jdbcClient;
        this.redisTemplate = redisTemplate;
    }

    @BeforeEach
    void resetState() {
        WIREMOCK.resetAll();
        deleteKeys("citelens:budget:gemini:*");
        deleteKeys("citelens:lock:traj:*");
        jdbcClient.sql("TRUNCATE TABLE author_trajectories, paper_authors, authors, paper_lenses, papers RESTART IDENTITY CASCADE").update();
    }

    @Test
    void capsPapersVerifiesEndpointQuotesChronologyDedupCachesAndMarksStale() throws Exception {
        long authorId = insertAuthor("A123456", "Alice Researcher");
        long[] ids = new long[7];
        for (int i = 0; i < 7; i++) {
            ids[i] = insertPaper("Paper " + i, 2018 + i, 100 - i, "VERIFIED_HIGH");
            linkAuthor(ids[i], authorId, 1, true);
            Instant ts = LocalDate.of(2026, 12, 1).plusDays(i).atStartOfDay().toInstant(ZoneOffset.UTC);
            insertLens(ids[i], "ABSTRACT_ONLY", ts, "sec0_s01", "Verified quote for paper " + i + ".");
        }
        long preprint = insertPaper("Preprint Ignored", 2016, 9999, "PREPRINT");
        linkAuthor(preprint, authorId, 1, false);
        insertLens(preprint, "ABSTRACT_ONLY", Instant.parse("2026-12-01T00:00:00Z"), "sec0_s01", "Preprint quote.");

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/papers/{id}/authors", ids[0]))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authors[0].openAlexAuthorId").value("A123456"))
                .andExpect(jsonPath("$.authors[0].peerReviewedPaperCount").value(7))
                .andExpect(jsonPath("$.authors[0].analyzedPaperCount").value(7));
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/papers/0/authors"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/authors/A123456/trajectory?allowEmpty=true"))
                .andExpect(status().isNoContent());
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/authors/A123456/trajectory"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("AUTHOR_NOT_FOUND"));

        stubGeminiTrajectory(ids[0], ids[1], ids[4]);
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/authors/A123456/trajectory/jobs")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.papers.length()").value(6))
                .andExpect(jsonPath("$.stale").value(false))
                .andExpect(jsonPath("$.omittedShiftCount").value(2))
                .andExpect(jsonPath("$.shifts[0].verificationStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.shifts[0].evidenceRefs.length()").value(1))
                .andExpect(jsonPath("$.shifts[0].evidenceRefs[0].verbatimQuote").value("Verified quote for paper 0."))
                .andExpect(jsonPath("$.shifts[1].verificationStatus").value("OMITTED_UNVERIFIED"))
                .andExpect(jsonPath("$.shifts[2].verificationStatus").value("OMITTED_UNVERIFIED"));

        // Fingerprint cache hit makes 0 extra LLM calls
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/authors/A123456/trajectory/jobs")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"forceRefresh\":false}"))
                .andExpect(status().isOk());
        WIREMOCK.verify(1, postRequestedFor(urlPathMatching("/models/.*:generateContent")));

        // forceRefresh=true bypasses cache
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/authors/A123456/trajectory/jobs")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"forceRefresh\":true}"))
                .andExpect(status().isOk());
        WIREMOCK.verify(2, postRequestedFor(urlPathMatching("/models/.*:generateContent")));

        // Upgrade ids[0] lens -> GET returns stale=true
        insertLens(ids[0], "FULL_TEXT_VERIFIED", Instant.parse("2026-12-15T00:00:00Z"),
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

        long p2 = insertPaper("Second Peer", 2023, 60, "PEER_REVIEWED");
        linkAuthor(p2, authorId, 1, true);
        insertLens(p2, "ABSTRACT_ONLY", Instant.parse("2026-12-03T00:00:00Z"), "sec0_s01", "Second valid quote.");
        WIREMOCK.stubFor(post(urlPathMatching("/models/.*:generateContent"))
                .willReturn(aResponse().withStatus(500)));
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/authors/A222222/trajectory/jobs"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.errorCode").value("EXTERNAL_LLM_ERROR"));
        assertThat(jdbcClient.sql("SELECT COUNT(*) FROM author_trajectories").query(Integer.class).single()).isZero();
    }

    private void deleteKeys(String pattern) {
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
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
                {"FRAMING":{"status":"VERIFIED","headline":"H","detail":"D","evidence":[{"sectionTitle":"Body","sentenceId":"%s","verbatimQuote":"%s","matchScore":1.0}]}}
                """.formatted(sentenceId, quote);
        jdbcClient.sql("""
                INSERT INTO paper_lenses (paper_id, source_mode, schema_version, prompt_version, axes_payload, verified_axis_count, model_name, created_at)
                VALUES (?, ?, 1, 'lens-v1.0', CAST(? AS jsonb), 1, 'gemini-helium', ?)
                """).params(paperId, mode, axes, Timestamp.from(createdAt)).update();
    }

    private void stubGeminiTrajectory(long p1, long p2, long unrelatedPaper) {
        String inner = """
                {
                  "overallEvolution": "초기 이론적 프레이밍에서 실용 시스템 최적화로 전환함.",
                  "shifts": [
                    {
                      "fromPaperId": %d, "toPaperId": %d, "axis": "FRAMING", "shiftSummary": "문제 정의 확장",
                      "evidenceRefs": [
                        {"paperId": %d, "sentenceId": "sec0_s01", "quote": "tampered"},
                        {"paperId": %d, "sentenceId": "sec0_s01", "quote": "duplicate"}
                      ]
                    },
                    {
                      "fromPaperId": %d, "toPaperId": %d, "axis": "LIMITATIONS", "shiftSummary": "무관 논문 근거",
                      "evidenceRefs": [{"paperId": %d, "sentenceId": "sec0_s01", "quote": "unrelated"}]
                    },
                    {
                      "fromPaperId": %d, "toPaperId": %d, "axis": "TRADEOFFS", "shiftSummary": "연대 역순",
                      "evidenceRefs": [{"paperId": %d, "sentenceId": "sec0_s01", "quote": "inverted"}]
                    }
                  ]
                }
                """.formatted(p1, p2, p1, p1, p1, p2, unrelatedPaper, p2, p1, p1)
                .replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
        WIREMOCK.stubFor(post(urlPathMatching("/models/.*:generateContent"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"" + inner
                                + "\"}]}}],\"usageMetadata\":{\"promptTokenCount\":200,\"candidatesTokenCount\":90}}")));
    }
}
