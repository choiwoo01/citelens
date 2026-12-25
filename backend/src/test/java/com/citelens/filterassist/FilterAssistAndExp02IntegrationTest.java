package com.citelens.filterassist;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.citelens.filterassist.application.port.out.FilterAssistCachePort;
import com.citelens.filterassist.application.port.out.FilterDryRunPort;
import com.citelens.filterassist.domain.CountMode;
import com.citelens.filterassist.domain.FilterAssistPreview;
import com.citelens.filterassist.domain.FilterPresetAst;
import com.citelens.filterassist.domain.PresetType;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.PaperSortBy;
import com.citelens.paper.domain.VenueTier;
import com.citelens.support.AbstractIntegrationTest;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.sql.Connection;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FilterAssistAndExp02IntegrationTest extends AbstractIntegrationTest {

    static final WireMockServer WIREMOCK = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());

    static {
        WIREMOCK.start();
    }

    @DynamicPropertySource
    static void overrideGemini(DynamicPropertyRegistry registry) {
        registry.add("citelens.llm.gemini.base-url", WIREMOCK::baseUrl);
        registry.add("citelens.llm.gemini.api-key", () -> "test-secret-gemini-key");
        registry.add("citelens.llm.gemini.filter-model", () -> "gemini-3.5-flash-lite");
        registry.add("citelens.llm.gemini.filter-thinking-level", () -> "minimal");
    }

    @AfterAll
    static void stopWireMock() {
        WIREMOCK.stop();
    }

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;
    private final FilterDryRunPort dryRunPort;
    private final FilterAssistCachePort cachePort;
    private final DataSource dataSource;

    @Autowired
    FilterAssistAndExp02IntegrationTest(
            MockMvc mockMvc, JdbcTemplate jdbcTemplate,
            StringRedisTemplate redisTemplate, FilterDryRunPort dryRunPort,
            FilterAssistCachePort cachePort, DataSource dataSource
    ) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
        this.redisTemplate = redisTemplate;
        this.dryRunPort = dryRunPort;
        this.cachePort = cachePort;
        this.dataSource = dataSource;
    }

    @BeforeEach
    void seedCorpus() {
        WIREMOCK.resetAll();
        Set<String> keys = redisTemplate.keys("citelens:fa:*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
        jdbcTemplate.execute("TRUNCATE TABLE outbox_events, analysis_jobs, paper_lenses, citation_edges, paper_external_ids, papers RESTART IDENTITY CASCADE");
        jdbcTemplate.execute("""
                INSERT INTO papers (
                    title, abstract_text, published_date, published_year, venue_tier,
                    domain_profile, document_type, review_status, categories,
                    has_code, citation_count, influential_citation_count, citation_acceleration
                )
                SELECT
                    CASE
                        WHEN g % 500 = 0 THEN 'SparseQuant Attention Paper ' || g
                        WHEN g <= 7000 THEN 'Retrieval Transformer Paper ' || g
                        WHEN g <= 8500 THEN 'Reasoning Citation Study ' || g
                        ELSE 'Attention Optimization Study ' || g
                    END,
                    CASE
                        WHEN g % 500 = 0 THEN 'Rare sparsequant kernel optimization benchmark.'
                        WHEN g <= 7000 THEN 'Dense retrieval and transformer ranking benchmark study.'
                        ELSE 'Neural reasoning and citation graph analysis.'
                    END,
                    make_date(2018 + (g % 8), 1 + (g % 12), 1),
                    2018 + (g % 8),
                    CASE WHEN g % 10 <= 6 THEN (CASE WHEN g % 3 = 0 THEN 'TOP_CONF' WHEN g % 3 = 1 THEN 'TOP_JOURNAL' ELSE 'OTHER_VENUE' END) ELSE 'PREPRINT_ONLY' END,
                    'CS_AI',
                    CASE WHEN g % 10 <= 6 THEN 'RESEARCH_ARTICLE' ELSE 'PREPRINT' END,
                    CASE
                        WHEN g % 10 = 9 THEN 'RETRACTED'
                        WHEN g % 10 IN (7, 8) THEN 'PREPRINT'
                        WHEN g % 10 <= 2 THEN 'VERIFIED_HIGH'
                        ELSE 'PEER_REVIEWED'
                    END,
                    ARRAY['cs.IR', 'cs.CL', 'cs.LG'],
                    (g % 2 = 0),
                    (g % 300) + 5,
                    (g % 80) + 1,
                    ((g % 40) + 1)::numeric(8,3)
                FROM generate_series(1, 10000) AS g
                """);
        jdbcTemplate.execute("ANALYZE papers");
    }

    @Test
    @Order(1)
    void returnsThreePresetsWithExcludedCountsAndCachesSubsequentCall() throws Exception {
        stubGeminiPresets(validPresetsJson());

        mockMvc.perform(post("/api/v1/filter-assist/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"RAG retrieval transformer ranking\",\"domainProfile\":\"CS_AI\",\"peerReviewedOnly\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.degradedMode").value(false))
                .andExpect(jsonPath("$.promptVersion").value("filter-assist-v1.0"))
                .andExpect(jsonPath("$.presets.length()").value(3))
                .andExpect(jsonPath("$.presets[0].cacheHit").value(false))
                .andExpect(jsonPath("$.presets[0].excludedPreprintCount").value(org.hamcrest.Matchers.greaterThan(0)))
                .andExpect(jsonPath("$.presets[0].excludedRetractedCount").value(org.hamcrest.Matchers.greaterThan(0)))
                .andExpect(jsonPath("$.presets[0].yearlyDistribution.length()").value(org.hamcrest.Matchers.greaterThan(0)))
                .andExpect(jsonPath("$.presets[0].samplePapers.length()").value(org.hamcrest.Matchers.lessThanOrEqualTo(2)));

        // Re-call hits Redis question + Dry-Run cache (no extra Gemini call)
        mockMvc.perform(post("/api/v1/filter-assist/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"  rag   retrieval transformer ranking \",\"domainProfile\":\"CS_AI\",\"peerReviewedOnly\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.presets[0].cacheHit").value(true));

        WIREMOCK.verify(1, postRequestedFor(urlPathEqualTo("/models/gemini-3.5-flash-lite:generateContent"))
                .withHeader("x-goog-api-key", equalTo("test-secret-gemini-key"))
                .withRequestBody(matchingJsonPath("$.generationConfig.responseJsonSchema"))
                .withRequestBody(matchingJsonPath("$.generationConfig.thinkingConfig.thinkingLevel", equalTo("minimal"))));
    }

    @Test
    @Order(2)
    void autoRelaxesZeroResultPresetWithoutReturningRetractedPapers() throws Exception {
        String impossibleJson = """
                {"candidates":[{"content":{"parts":[{"text":"{\\"presets\\":[{\\"preset_type\\":\\"FOUNDATIONAL_LINEAGE\\",\\"rationale\\":\\"불가능 조건\\",\\"keywords\\":[\\"zzznonexistent\\"],\\"categories\\":[\\"cs.IR\\"],\\"year_from\\":2025,\\"year_to\\":2025,\\"venue_tiers\\":[\\"TOP_CONF\\"],\\"has_code\\":true,\\"min_citations\\":999999,\\"sort_by\\":\\"CITATION_COUNT\\"},{\\"preset_type\\":\\"RECENT_MOMENTUM\\",\\"rationale\\":\\"최신 연구\\",\\"keywords\\":[\\"retrieval\\"],\\"categories\\":[\\"cs.IR\\"],\\"year_from\\":2022,\\"year_to\\":null,\\"venue_tiers\\":[\\"TOP_CONF\\",\\"TOP_JOURNAL\\",\\"OTHER_VENUE\\"],\\"has_code\\":null,\\"min_citations\\":0,\\"sort_by\\":\\"CITATION_ACCELERATION\\"},{\\"preset_type\\":\\"PRACTICAL_IMPLEMENTATION\\",\\"rationale\\":\\"코드 공개\\",\\"keywords\\":[\\"retrieval\\"],\\"categories\\":[\\"cs.CL\\"],\\"year_from\\":null,\\"year_to\\":null,\\"venue_tiers\\":[\\"TOP_CONF\\",\\"TOP_JOURNAL\\",\\"OTHER_VENUE\\"],\\"has_code\\":true,\\"min_citations\\":0,\\"sort_by\\":\\"INFLUENTIAL_CITATIONS\\"}]}"}]}}]}
                """;
        stubGeminiPresets(impossibleJson);

        mockMvc.perform(post("/api/v1/filter-assist/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"ultra rare impossible query\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.presets[0].estimatedCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.presets[0].fallbackBroadened").value(true))
                .andExpect(jsonPath("$.presets[0].relaxationHistory.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$.presets[0].samplePapers[0].reviewStatus").value(org.hamcrest.Matchers.not("RETRACTED")));
    }

    @Test
    @Order(3)
    void rejectsShortQuestionWithRfc7807ProblemDetail() throws Exception {
        mockMvc.perform(post("/api/v1/filter-assist/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"a\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
    }

    @Test
    @Order(4)
    void exp02LogsRawFullCountVsCappedPartialGinAndRedisCache() throws Exception {
        // Before: unindexed ILIKE full COUNT(*) + GROUP BY
        String beforeSql = """
                SELECT published_year, COUNT(*) FROM papers
                WHERE merged_into_id IS NULL AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')
                  AND (title ILIKE '%retrieval%' OR abstract_text ILIKE '%retrieval%')
                GROUP BY published_year ORDER BY published_year
                """;
        List<String> beforePlan = jdbcTemplate.queryForList("EXPLAIN (ANALYZE, BUFFERS) " + beforeSql, String.class);
        long bStart = System.nanoTime();
        for (int i = 0; i < 10; i++) {
            jdbcTemplate.queryForList(beforeSql);
        }
        double beforeAvgMs = (System.nanoTime() - bStart) / 10_000_000.0;

        // After (SQL only, broad keyword -> LIMIT 1001 short-circuit)
        String afterBroadSql = """
                WITH matched AS (
                    SELECT published_year FROM papers
                    WHERE merged_into_id IS NULL AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')
                      AND domain_profile = 'CS_AI' AND search_vector @@ plainto_tsquery('english', 'retrieval')
                    LIMIT 1001
                ) SELECT published_year, COUNT(*) FROM matched GROUP BY published_year ORDER BY published_year
                """;
        List<String> afterBroadPlan = jdbcTemplate.queryForList("EXPLAIN (ANALYZE, BUFFERS) " + afterBroadSql, String.class);
        long abStart = System.nanoTime();
        for (int i = 0; i < 10; i++) {
            jdbcTemplate.queryForList(afterBroadSql);
        }
        double afterBroadSqlAvgMs = (System.nanoTime() - abStart) / 10_000_000.0;

        // After (selective keyword -> natural partial GIN index scan, ZERO planner hints)
        String afterSelectiveSql = """
                WITH matched AS (
                    SELECT published_year FROM papers
                    WHERE merged_into_id IS NULL AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')
                      AND domain_profile = 'CS_AI' AND search_vector @@ plainto_tsquery('english', 'sparsequant')
                    LIMIT 1001
                ) SELECT published_year, COUNT(*) FROM matched GROUP BY published_year ORDER BY published_year
                """;
        List<String> afterSelectivePlan = jdbcTemplate.queryForList("EXPLAIN (ANALYZE, BUFFERS) " + afterSelectiveSql, String.class);
        assertThat(String.join("\n", afterSelectivePlan)).contains("idx_papers_peer_reviewed_fts");
        long asStart = System.nanoTime();
        for (int i = 0; i < 10; i++) {
            jdbcTemplate.queryForList(afterSelectiveSql);
        }
        double afterSelectiveSqlAvgMs = (System.nanoTime() - asStart) / 10_000_000.0;

        // Full service cold (SET LOCAL + yearly + excluded + samples) vs Redis HTTP warm
        FilterPresetAst ast = new FilterPresetAst(
                PresetType.FOUNDATIONAL_LINEAGE, "exp02", List.of("retrieval"), List.of(),
                null, null, List.of(VenueTier.TOP_CONF, VenueTier.TOP_JOURNAL, VenueTier.OTHER_VENUE),
                null, 0, PaperSortBy.CITATION_COUNT
        );
        long cStart = System.nanoTime();
        FilterAssistPreview.DryRunMetrics cold = null;
        for (int i = 0; i < 10; i++) {
            cold = dryRunPort.executeDryRun(ast, DomainProfile.CS_AI, true);
        }
        double coldServiceAvgMs = (System.nanoTime() - cStart) / 10_000_000.0;
        assertThat(cold.countMode()).isEqualTo(CountMode.CAPPED);
        assertThat(cold.estimatedCount()).isEqualTo(1000);

        stubGeminiPresets(validPresetsJson());
        long hcStart = System.nanoTime();
        mockMvc.perform(post("/api/v1/filter-assist/preview")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"exp02 retrieval benchmark\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.presets[0].cacheHit").value(false));
        double coldHttpMs = (System.nanoTime() - hcStart) / 1_000_000.0;

        long wStart = System.nanoTime();
        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/v1/filter-assist/preview")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"question\":\"exp02 retrieval benchmark\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.presets[0].cacheHit").value(true));
        }
        double warmHttpAvgMs = (System.nanoTime() - wStart) / 10_000_000.0;

        System.out.printf("[EXP-02] before_ilike_sql_ms=%.3f | after_capped_sql_ms=%.3f | after_selective_gin_ms=%.3f | cold_service_ms=%.3f | cold_http_ms=%.3f | warm_redis_http_ms=%.3f | mode=%s | est=%d%n",
                beforeAvgMs, afterBroadSqlAvgMs, afterSelectiveSqlAvgMs, coldServiceAvgMs, coldHttpMs, warmHttpAvgMs, cold.countMode(), cold.estimatedCount());
        System.out.println("[EXP-02 BEFORE EXPLAIN]\n" + String.join("\n", beforePlan));
        System.out.println("[EXP-02 AFTER BROAD EXPLAIN]\n" + String.join("\n", afterBroadPlan));
        System.out.println("[EXP-02 AFTER SELECTIVE EXPLAIN]\n" + String.join("\n", afterSelectivePlan));
    }

    @Test
    @Order(5)
    void fallsBackToRuleBasedPresetsOn429WithoutLeakingApiKey() throws Exception {
        WIREMOCK.stubFor(WireMock.post(urlPathEqualTo("/models/gemini-3.5-flash-lite:generateContent"))
                .willReturn(aResponse().withStatus(429).withBody("rate limit exceeded")));

        MvcResult result = mockMvc.perform(post("/api/v1/filter-assist/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"RAG 검색 최적화 연구\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.degradedMode").value(true))
                .andExpect(jsonPath("$.presets.length()").value(3))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).doesNotContain("test-secret-gemini-key");
    }

    @Test
    @Order(6)
    void fallsBackToApproximateCountWithout25P02WhenStatementTimeoutOccurs() throws Exception {
        FilterPresetAst ast = new FilterPresetAst(
                PresetType.FOUNDATIONAL_LINEAGE, "timeout-fallback", List.of("retrieval"), List.of(),
                null, null, List.of(VenueTier.TOP_CONF, VenueTier.TOP_JOURNAL, VenueTier.OTHER_VENUE),
                null, 0, PaperSortBy.CITATION_COUNT
        );
        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<?> lockHolder = executor.submit(() -> {
            try (Connection conn = dataSource.getConnection()) {
                conn.setAutoCommit(false);
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("LOCK TABLE papers IN ACCESS EXCLUSIVE MODE");
                }
                locked.countDown();
                release.await(5, TimeUnit.SECONDS);
                conn.rollback();
            }
            return null;
        });

        try {
            assertThat(locked.await(5, TimeUnit.SECONDS)).isTrue();
            FilterAssistPreview.DryRunMetrics metrics = dryRunPort.executeDryRun(ast, DomainProfile.CS_AI, true);
            assertThat(metrics.countMode()).isEqualTo(CountMode.APPROXIMATE);
            assertThat(metrics.estimatedCount()).isGreaterThanOrEqualTo(10_000);
        } finally {
            release.countDown();
            lockHolder.get(5, TimeUnit.SECONDS);
            executor.shutdownNow();
        }

        // Subsequent call proves the pooled JDBC connection was cleanly rolled back and is reusable.
        FilterAssistPreview.DryRunMetrics recovered = dryRunPort.executeDryRun(ast, DomainProfile.CS_AI, true);
        assertThat(recovered.countMode()).isEqualTo(CountMode.CAPPED);
        assertThat(recovered.estimatedCount()).isEqualTo(1000);
    }

    @Test
    @Order(7)
    void dryRunLockReleaseRejectsForeignOwnerToken() {
        String hash = "owner-token-test-hash";
        String lockKey = "citelens:fa:lock:" + hash;
        Optional<String> tokenA = cachePort.tryAcquireDryRunLock(hash);
        assertThat(tokenA).isPresent();
        assertThat(redisTemplate.opsForValue().get(lockKey)).isEqualTo(tokenA.get());

        // Simulate TTL expiry and another worker acquiring the same lock key.
        redisTemplate.opsForValue().set(lockKey, "foreign-owner-token");
        assertThat(cachePort.releaseDryRunLock(hash, tokenA.get())).isFalse();
        assertThat(redisTemplate.opsForValue().get(lockKey)).isEqualTo("foreign-owner-token");

        assertThat(cachePort.releaseDryRunLock(hash, "foreign-owner-token")).isTrue();
        assertThat(redisTemplate.opsForValue().get(lockKey)).isNull();
    }

    private void stubGeminiPresets(String responseBody) {
        WIREMOCK.stubFor(WireMock.post(urlPathEqualTo("/models/gemini-3.5-flash-lite:generateContent"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(responseBody)));
    }

    private String validPresetsJson() {
        return """
                {"candidates":[{"content":{"parts":[{"text":"{\\"presets\\":[{\\"preset_type\\":\\"FOUNDATIONAL_LINEAGE\\",\\"rationale\\":\\"핵심 검색 기반 연구\\",\\"keywords\\":[\\"retrieval\\"],\\"categories\\":[\\"cs.IR\\"],\\"year_from\\":null,\\"year_to\\":null,\\"venue_tiers\\":[\\"TOP_CONF\\",\\"TOP_JOURNAL\\"],\\"has_code\\":null,\\"min_citations\\":20,\\"sort_by\\":\\"CITATION_COUNT\\"},{\\"preset_type\\":\\"RECENT_MOMENTUM\\",\\"rationale\\":\\"최신 급상승 연구\\",\\"keywords\\":[\\"transformer\\"],\\"categories\\":[\\"cs.CL\\"],\\"year_from\\":2022,\\"year_to\\":null,\\"venue_tiers\\":[\\"TOP_CONF\\",\\"TOP_JOURNAL\\",\\"OTHER_VENUE\\"],\\"has_code\\":null,\\"min_citations\\":0,\\"sort_by\\":\\"CITATION_ACCELERATION\\"},{\\"preset_type\\":\\"PRACTICAL_IMPLEMENTATION\\",\\"rationale\\":\\"코드 공개 구현 연구\\",\\"keywords\\":[\\"retrieval\\",\\"transformer\\"],\\"categories\\":[\\"cs.IR\\",\\"cs.LG\\"],\\"year_from\\":null,\\"year_to\\":null,\\"venue_tiers\\":[\\"TOP_CONF\\",\\"TOP_JOURNAL\\",\\"OTHER_VENUE\\"],\\"has_code\\":true,\\"min_citations\\":0,\\"sort_by\\":\\"INFLUENTIAL_CITATIONS\\"}]}"}]}}]}
                """;
    }
}
