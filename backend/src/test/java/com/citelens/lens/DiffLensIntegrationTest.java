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
    private final StringRedisTemplate redisTemplate;

    @Autowired
    DiffLensIntegrationTest(MockMvc mockMvc, JdbcClient jdbcClient, StringRedisTemplate redisTemplate) {
        this.mockMvc = mockMvc;
        this.jdbcClient = jdbcClient;
        this.redisTemplate = redisTemplate;
    }

    @BeforeEach
    void resetState() {
        WIREMOCK.resetAll();
        deleteKeys("citelens:budget:gemini:*");
        deleteKeys("citelens:lock:diff:*");
        jdbcClient.sql("TRUNCATE TABLE lens_comparisons, outbox_events, analysis_jobs, paper_lenses, papers RESTART IDENTITY CASCADE").update();
    }

    @Test
    void returnsZeroLlmMatrixSynthesizesWithOrderInvariantCacheAndInvalidatesOnUpgrade() throws Exception {
        long p1 = insertPaper("Transformer", 2017, "VERIFIED_HIGH");
        long p2 = insertPaper("RAG", 2020, "PEER_REVIEWED");
        insertLens(p1, "ABSTRACT_ONLY", "lens-v1.0", Instant.parse("2026-12-01T00:00:00Z"), "Self-attention replaces recurrence.");
        insertLens(p2, "ABSTRACT_ONLY", "lens-v1.0", Instant.parse("2026-12-02T00:00:00Z"), "Retrieval grounds generation.");

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[" + p1 + "," + p2 + "],\"includeSynthesis\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matrix.length()").value(5))
                .andExpect(jsonPath("$.missingLensPaperIds.length()").value(0))
                .andExpect(jsonPath("$.synthesis").doesNotExist());
        WIREMOCK.verify(0, postRequestedFor(urlPathMatching("/models/.*:generateContent")));

        stubGeminiSynthesis(p1, p2, 99999L, "초기 합의 요약", "INVALID_AXIS", -10);
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[" + p1 + "," + p2 + "],\"includeSynthesis\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.synthesis.cacheHit").value(false))
                .andExpect(jsonPath("$.synthesis.consensus[0].citedPaperIds.length()").value(2))
                .andExpect(jsonPath("$.synthesis.conflicts.length()").value(0))
                .andExpect(jsonPath("$.synthesis.researchGaps.length()").value(0))
                .andExpect(jsonPath("$.synthesis.promptTokens").value(0));

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[" + p2 + "," + p1 + "],\"includeSynthesis\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.synthesis.cacheHit").value(true));
        WIREMOCK.verify(1, postRequestedFor(urlPathMatching("/models/.*:generateContent")));

        insertLens(p1, "FULL_TEXT_VERIFIED", "lens-v1.0", Instant.parse("2026-12-03T00:00:00Z"), "Full-text verified attention framing.");
        String longKorean = "가".repeat(450);
        stubGeminiSynthesis(p1, p2, p2, longKorean, "LIMITATIONS", 80);
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[" + p1 + "," + p2 + "],\"includeSynthesis\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.synthesis.cacheHit").value(false));
        WIREMOCK.verify(2, postRequestedFor(urlPathMatching("/models/.*:generateContent")));
    }

    @Test
    void enforcesValidationZeroSideEffectsOn422MalformedJsonAndFaultPath() throws Exception {
        long p1 = insertPaper("Valid Analyzed", 2022, "VERIFIED_HIGH");
        long p2 = insertPaper("Valid Missing Peer", 2023, "PEER_REVIEWED");
        long pPreprint = insertPaper("Preprint Missing", 2024, "PREPRINT");
        long pRetracted = insertPaper("Retracted Paper", 2021, "RETRACTED");
        insertLens(p1, "ABSTRACT_ONLY", "lens-v1.0", Instant.parse("2026-12-01T00:00:00Z"), "Analyzed framing.");

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON).content("{not-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.traceId").exists());

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"paperIds\":[" + p1 + "," + p1 + "]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"paperIds\":[" + p1 + ",999999]}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PAPER_NOT_FOUND"));
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"paperIds\":[" + p1 + "," + pRetracted + "]}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("UNPROCESSABLE_ENTITY"));

        // F-08: includeSynthesis + enqueueMissing with <2 lenses must return 422 and enqueue 0 Outbox jobs
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[" + p1 + "," + p2 + "],\"includeSynthesis\":true,\"enqueueMissing\":true}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("UNPROCESSABLE_ENTITY"));
        assertThat(jdbcClient.sql("SELECT COUNT(*) FROM analysis_jobs").query(Integer.class).single()).isZero();

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[" + p1 + "," + p2 + "," + pPreprint + "],\"enqueueMissing\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enqueuedJobs.length()").value(1))
                .andExpect(jsonPath("$.enqueuedJobs[0].paperId").value(p2))
                .andExpect(jsonPath("$.skippedEnqueuePaperIds[0]").value(pPreprint));

        insertLens(p2, "ABSTRACT_ONLY", "lens-v1.0", Instant.parse("2026-12-02T00:00:00Z"), "Second framing.");
        WIREMOCK.stubFor(post(urlPathMatching("/models/.*:generateContent"))
                .willReturn(aResponse().withStatus(500).withBody("{\"error\":\"boom\"}")));
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paperIds\":[" + p1 + "," + p2 + "],\"includeSynthesis\":true}"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.errorCode").value("EXTERNAL_LLM_ERROR"));
        assertThat(jdbcClient.sql("SELECT COUNT(*) FROM lens_comparisons").query(Integer.class).single()).isZero();
    }

    @Test
    void concurrentUncachedSynthesisInvokesGeminiOnlyOnceViaSingleFlightLock() throws Exception {
        long p1 = insertPaper("Conc A", 2022, "VERIFIED_HIGH");
        long p2 = insertPaper("Conc B", 2023, "PEER_REVIEWED");
        insertLens(p1, "ABSTRACT_ONLY", "lens-v1.0", Instant.parse("2026-12-01T00:00:00Z"), "Quote A.");
        insertLens(p2, "ABSTRACT_ONLY", "lens-v1.0", Instant.parse("2026-12-02T00:00:00Z"), "Quote B.");

        String inner = ("{\"executiveSummary\":\"동시 요청 단일 실행\",\"consensus\":[{\"axis\":\"FRAMING\",\"summary\":\"합의\",\"citedPaperIds\":["
                + p1 + "," + p2 + "]}],\"conflicts\":[],\"researchGaps\":[]}")
                .replace("\"", "\\\"");
        WIREMOCK.stubFor(post(urlPathMatching("/models/.*:generateContent"))
                .willReturn(aResponse().withFixedDelay(250).withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"" + inner
                                + "\"}]}}],\"usageMetadata\":{\"promptTokenCount\":50,\"candidatesTokenCount\":40}}")));

        var latch = new java.util.concurrent.CountDownLatch(1);
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var f1 = pool.submit(() -> {
                latch.await();
                return mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"paperIds\":[" + p1 + "," + p2 + "],\"includeSynthesis\":true}"))
                        .andReturn().getResponse().getStatus();
            });
            var f2 = pool.submit(() -> {
                latch.await();
                return mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/lenses/compare")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"paperIds\":[" + p2 + "," + p1 + "],\"includeSynthesis\":true}"))
                        .andReturn().getResponse().getStatus();
            });
            latch.countDown();
            assertThat(java.util.List.of(f1.get(), f2.get())).containsExactly(200, 200);
        } finally {
            pool.shutdownNow();
        }
        WIREMOCK.verify(1, postRequestedFor(urlPathMatching("/models/.*:generateContent")));
    }

    private void deleteKeys(String pattern) {
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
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

    private void stubGeminiSynthesis(long p1, long p2, long extraId, String execSummary, String gapAxis, int promptTokens) {
        String inner = """
                {
                  "executiveSummary": "%s",
                  "consensus": [{"axis": "FRAMING", "summary": "공통 문제의식", "citedPaperIds": [%d, %d, %d]}],
                  "conflicts": [{"axis": "TRADEOFFS", "summary": "환각 논문만 인용", "citedPaperIds": [88888]}],
                  "researchGaps": [{"axis": "%s", "summary": "장문 일반화 한계", "citedPaperIds": [%d]}]
                }
                """.formatted(execSummary, p1, p2, extraId, gapAxis, p1)
                .replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
        WIREMOCK.stubFor(post(urlPathMatching("/models/.*:generateContent"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"" + inner
                                + "\"}]}}],\"usageMetadata\":{\"promptTokenCount\":" + promptTokens
                                + ",\"candidatesTokenCount\":80}}")));
    }
}
