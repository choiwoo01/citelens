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
class DiffLensIntegrationTest extends AbstractIntegrationTest {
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
    DiffLensIntegrationTest(MockMvc mockMvc, JdbcClient jdbcClient) {
        this.mockMvc = mockMvc;
        this.jdbcClient = jdbcClient;
    }

    @BeforeEach
    void resetState() {
        WIREMOCK.resetAll();
        jdbcClient.sql("TRUNCATE TABLE lens_comparisons, outbox_events, analysis_jobs, paper_lenses, papers RESTART IDENTITY CASCADE").update();
    }

    @Test
    void returnsZeroLlmMatrixSynthesizesWithOrderInvariantCacheAndInvalidatesOnUpgrade() throws Exception {
        long p1 = insertPaper("Transformer", 2017, "VERIFIED_HIGH");
        long p2 = insertPaper("RAG", 2020, "PEER_REVIEWED");
        insertLens(p1, "ABSTRACT_ONLY", "lens-v1.0", Instant.parse("2026-12-01T00:00:00Z"), "Self-attention replaces recurrence.");
        insertLens(p2, "ABSTRACT_ONLY", "lens-v1.0", Instant.parse("2026-12-02T00:00:00Z"), "Retrieval grounds generation.");

        // 0-LLM matrix works with zero Gemini calls
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[" + p1 + "," + p2 + "],\"includeSynthesis\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matrix.length()").value(5))
                .andExpect(jsonPath("$.missingLensPaperIds.length()").value(0))
                .andExpect(jsonPath("$.synthesis").doesNotExist());
        WIREMOCK.verify(0, postRequestedFor(urlPathMatching("/models/.*:generateContent")));

        // Stub Gemini synthesis including a hallucinated paperId (99999) that must be stripped
        stubGeminiSynthesis(p1, p2, 99999L, "초기 합의 요약");

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[" + p1 + "," + p2 + "],\"includeSynthesis\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.synthesis.cacheHit").value(false))
                .andExpect(jsonPath("$.synthesis.consensus[0].citedPaperIds.length()").value(2))
                .andExpect(jsonPath("$.synthesis.conflicts.length()").value(0));

        // Reversed order [p2, p1] must hit cache with 0 additional LLM calls
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[" + p2 + "," + p1 + "],\"includeSynthesis\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.synthesis.cacheHit").value(true));
        WIREMOCK.verify(1, postRequestedFor(urlPathMatching("/models/.*:generateContent")));

        // Upgrading p1 to FULL_TEXT_VERIFIED must invalidate hash and trigger fresh synthesis
        insertLens(p1, "FULL_TEXT_VERIFIED", "lens-v1.0", Instant.parse("2026-12-03T00:00:00Z"), "Full-text verified attention framing.");
        stubGeminiSynthesis(p1, p2, p2, "본문 승격 후 재종합");

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[" + p1 + "," + p2 + "],\"includeSynthesis\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.synthesis.cacheHit").value(false))
                .andExpect(jsonPath("$.synthesis.executiveSummary").value("본문 승격 후 재종합"));
        WIREMOCK.verify(2, postRequestedFor(urlPathMatching("/models/.*:generateContent")));
    }

    @Test
    void enforcesValidationRetractedBlockMissingEnqueueAndFaultPath() throws Exception {
        long p1 = insertPaper("Valid Analyzed", 2022, "VERIFIED_HIGH");
        long p2 = insertPaper("Valid Missing Peer", 2023, "PEER_REVIEWED");
        long pPreprint = insertPaper("Preprint Missing", 2024, "PREPRINT");
        long pRetracted = insertPaper("Retracted Paper", 2021, "RETRACTED");
        insertLens(p1, "ABSTRACT_ONLY", "lens-v1.0", Instant.parse("2026-12-01T00:00:00Z"), "Analyzed framing.");

        // 400 on < 2 distinct papers ([p1, p1]) or > 5 papers
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[" + p1 + "," + p1 + "]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[1,2,3,4,5,6]}"))
                .andExpect(status().isBadRequest());

        // 404 on unknown paper
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[" + p1 + ",999999]}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PAPER_NOT_FOUND"));

        // 422 on RETRACTED
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[" + p1 + "," + pRetracted + "]}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("UNPROCESSABLE_ENTITY"));

        // 422 when synthesis requested with < 2 analyzed lenses
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[" + p1 + "," + p2 + "],\"includeSynthesis\":true}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("UNPROCESSABLE_ENTITY"));

        // enqueueMissing enqueues eligible peer-reviewed paper and skips PREPRINT cleanly
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[" + p1 + "," + p2 + "," + pPreprint + "],\"enqueueMissing\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enqueuedJobs.length()").value(1))
                .andExpect(jsonPath("$.enqueuedJobs[0].paperId").value(p2))
                .andExpect(jsonPath("$.skippedEnqueuePaperIds[0]").value(pPreprint));

        // Fault path: Gemini 500 returns 502 EXTERNAL_LLM_ERROR and stores nothing in lens_comparisons
        insertLens(p2, "ABSTRACT_ONLY", "lens-v1.0", Instant.parse("2026-12-02T00:00:00Z"), "Second framing.");
        WIREMOCK.stubFor(post(urlPathMatching("/models/.*:generateContent"))
                .willReturn(aResponse().withStatus(500).withBody("{\"error\":\"boom\"}")));
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[" + p1 + "," + p2 + "],\"includeSynthesis\":true}"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.errorCode").value("EXTERNAL_LLM_ERROR"));
        Integer stored = jdbcClient.sql("SELECT COUNT(*) FROM lens_comparisons").query(Integer.class).single();
        assertThat(stored).isZero();
    }

    private long insertPaper(String title, int year, String reviewStatus) {
        return jdbcClient.sql(
                "INSERT INTO papers (title, published_year, venue_tier, review_status) VALUES (?, ?, 'TOP_CONF', ?) RETURNING id")
                .params(title, year, reviewStatus).query(Long.class).single();
    }

    private void insertLens(long paperId, String sourceMode, String promptVersion, Instant createdAt, String quote) {
        String axes = """
                {
                  "FRAMING": {"status":"VERIFIED","headline":"Framing H","detail":"Framing D","evidence":[{"sectionTitle":"Abstract","sentenceId":"sec0_s01","verbatimQuote":"%s","matchScore":1.0}]},
                  "ASSUMPTIONS": {"status":"VERIFIED","headline":"Assump H","detail":"Assump D","evidence":[{"sectionTitle":"Abstract","sentenceId":"sec0_s01","verbatimQuote":"%s","matchScore":1.0}]},
                  "POSITIONING": {"status":"VERIFIED","prior_approach":"Prior","differentiation":"Diff","evidence":[{"sectionTitle":"Abstract","sentenceId":"sec0_s01","verbatimQuote":"%s","matchScore":1.0}]},
                  "TRADEOFFS": {"status":"VERIFIED","gain":"Gain","cost_or_constraint":"Cost","evidence":[{"sectionTitle":"Abstract","sentenceId":"sec0_s01","verbatimQuote":"%s","matchScore":1.0}]},
                  "LIMITATIONS": {"status":"VERIFIED","boundary":"Bound","unsolved_point":"Gap","evidence":[{"sectionTitle":"Abstract","sentenceId":"sec0_s01","verbatimQuote":"%s","matchScore":1.0}]}
                }
                """.formatted(quote, quote, quote, quote, quote);
        jdbcClient.sql("""
                INSERT INTO paper_lenses (paper_id, source_mode, schema_version, prompt_version, axes_payload, verified_axis_count, model_name, created_at)
                VALUES (?, ?, 1, ?, CAST(? AS jsonb), 5, 'gemini-helium', ?)
                """).params(paperId, sourceMode, promptVersion, axes, Timestamp.from(createdAt)).update();
    }

    private void stubGeminiSynthesis(long p1, long p2, long extraOrHallucinatedId, String execSummary) {
        String inner = """
                {
                  "executiveSummary": "%s",
                  "consensus": [{"axis": "FRAMING", "summary": "공통 문제의식", "citedPaperIds": [%d, %d, %d]}],
                  "conflicts": [{"axis": "TRADEOFFS", "summary": "환각 논문만 인용", "citedPaperIds": [%d]}],
                  "researchGaps": [{"axis": "LIMITATIONS", "summary": "장문 일반화 한계", "citedPaperIds": [%d]}]
                }
                """.formatted(execSummary, p1, p2, extraOrHallucinatedId,
                extraOrHallucinatedId == p2 ? 88888L : extraOrHallucinatedId, p1)
                .replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
        WIREMOCK.stubFor(post(urlPathMatching("/models/.*:generateContent"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"" + inner
                                + "\"}]}}],\"usageMetadata\":{\"promptTokenCount\":120,\"candidatesTokenCount\":80}}")));
    }
}
