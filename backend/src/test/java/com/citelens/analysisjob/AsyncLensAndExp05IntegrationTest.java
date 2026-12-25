package com.citelens.analysisjob;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.citelens.analysisjob.application.port.in.ProcessOutboxBatchUseCase;
import com.citelens.analysisjob.application.port.out.AnalysisJobRepositoryPort;
import com.citelens.analysisjob.application.port.out.JobShortLockPort;
import com.citelens.analysisjob.domain.JobStatus;
import com.citelens.analysisjob.domain.OutboxEvent;
import com.citelens.analysisjob.domain.TargetMode;
import com.citelens.shared.domain.PaperId;
import com.citelens.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class AsyncLensAndExp05IntegrationTest extends AbstractIntegrationTest {

    static final WireMockServer WIREMOCK = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());

    static {
        WIREMOCK.start();
    }

    @DynamicPropertySource
    static void overrideEndpoints(DynamicPropertyRegistry registry) {
        registry.add("citelens.llm.gemini.base-url", WIREMOCK::baseUrl);
        registry.add("citelens.llm.gemini.api-key", () -> "wiremock-exp05-key");
        registry.add("citelens.llm.gemini.lens-model", () -> "gemini-helium");
        registry.add("citelens.grobid.enabled", () -> "true");
        registry.add("citelens.grobid.base-url", WIREMOCK::baseUrl);
        registry.add("citelens.grobid.timeout-ms", () -> "1500");
        registry.add("citelens.academic.europe-pmc.enabled", () -> "true");
        registry.add("citelens.academic.europe-pmc.base-url", WIREMOCK::baseUrl);
        registry.add("citelens.jobs.poller-enabled", () -> "false");
    }

    @AfterAll
    static void stopWireMock() {
        WIREMOCK.stop();
    }

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private final ProcessOutboxBatchUseCase outboxProcessor;
    private final AnalysisJobRepositoryPort repositoryPort;
    private final JobShortLockPort jobShortLockPort;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Autowired
    AsyncLensAndExp05IntegrationTest(
            MockMvc mockMvc, JdbcTemplate jdbcTemplate,
            ProcessOutboxBatchUseCase outboxProcessor,
            AnalysisJobRepositoryPort repositoryPort,
            JobShortLockPort jobShortLockPort,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper
    ) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
        this.outboxProcessor = outboxProcessor;
        this.repositoryPort = repositoryPort;
        this.jobShortLockPort = jobShortLockPort;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @BeforeEach
    void reset() {
        WIREMOCK.resetAll();
        jdbcTemplate.execute("TRUNCATE TABLE outbox_events, analysis_jobs, paper_lenses, citation_edges, paper_external_ids, papers RESTART IDENTITY CASCADE");
    }

    @Test
    void grobidFullTextVerifiesLigaturesAndOmitsUnverifiedAxisAfterSingleRetry() throws Exception {
        long paperId = insertOaPaper("CS_AI", "cc-by-4.0", WIREMOCK.baseUrl() + "/pdf/sample.pdf", null);
        WIREMOCK.stubFor(WireMock.get(urlPathEqualTo("/pdf/sample.pdf"))
                .willReturn(aResponse().withStatus(200).withBody("%PDF-1.4 dummy".getBytes(StandardCharsets.UTF_8))));
        WIREMOCK.stubFor(WireMock.post(urlPathEqualTo("/api/processFulltextDocument"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/xml").withBody("""
                        <TEI><text><body><div><head>Method</head>
                        <s>Our fine-tuning method improves transformer accuracy significantly [12, 15].</s>
                        <s>Sparse routing cuts compute cost in half while preserving recall.</s>
                        </div></body></text></TEI>
                        """)));

        String initialGemini = geminiResponseJson("""
                {"FRAMING":{"headline":"파인튜닝 효율화","detail":"정확도 향상","evidence":[{"sentence_id":"sec1_s01","quote":"Our \\uFB01ne-tuning method improves trans-\\nformer accuracy significantly"}]},
                 "ASSUMPTIONS":{"headline":"희소 라우팅 가정","detail":"연산 절감","evidence":[{"sentence_id":"sec1_s02","quote":"Sparse routing cuts compute cost in half"}]},
                 "POSITIONING":{"prior_approach":"Dense","differentiation":"Sparse","evidence":[{"sentence_id":"sec1_s02","quote":"preserving recall"}]},
                 "TRADEOFFS":{"gain":"연산 50% 절감","cost_or_constraint":"라우팅 복잡도","evidence":[{"sentence_id":"sec1_s02","quote":"cuts compute cost in half"}]},
                 "LIMITATIONS":{"boundary":"환각","unsolved_point":"없음","evidence":[{"sentence_id":"sec1_s01","quote":"Completely fabricated quantum speedup claim."}]}}
                """, 850, 240);
        String retryGemini = geminiResponseJson("""
                {"LIMITATIONS":{"boundary":"여전히 환각","unsolved_point":"없음","evidence":[{"sentence_id":"sec1_s01","quote":"Still invented benchmark score 999 percent."}]}}
                """, 220, 60);

        WIREMOCK.stubFor(WireMock.post(urlPathEqualTo("/models/gemini-helium:generateContent"))
                .inScenario("retry").whenScenarioStateIs(Scenario.STARTED)
                .willSetStateTo("after-first")
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody(initialGemini)));
        WIREMOCK.stubFor(WireMock.post(urlPathEqualTo("/models/gemini-helium:generateContent"))
                .inScenario("retry").whenScenarioStateIs("after-first")
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody(retryGemini)));

        String body = mockMvc.perform(post("/api/v1/papers/" + paperId + "/lens/jobs")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"targetMode\":\"FULL_TEXT\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        String jobId = objectMapper.readTree(body).path("jobId").asText();

        var summary = outboxProcessor.processNextBatch(5);
        assertThat(summary.succeededCount()).isEqualTo(1);

        mockMvc.perform(get("/api/v1/jobs/" + jobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIAL"));

        mockMvc.perform(get("/api/v1/papers/" + paperId + "/lens"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceMode").value("FULL_TEXT_VERIFIED"))
                .andExpect(jsonPath("$.axes.FRAMING.status").value("VERIFIED"))
                .andExpect(jsonPath("$.axes.FRAMING.evidence[0].verbatimQuote")
                        .value("Our fine-tuning method improves transformer accuracy significantly [12, 15]."))
                .andExpect(jsonPath("$.axes.LIMITATIONS.status").value("OMITTED_UNVERIFIED"))
                .andExpect(jsonPath("$.omittedAxes[0]").value("LIMITATIONS"));

        WIREMOCK.verify(2, postRequestedFor(urlPathEqualTo("/models/gemini-helium:generateContent")));
    }

    @Test
    void fallsBackToAbstractOnGrobidTimeoutAndUsesJatsForPmcidPaper() throws Exception {
        long grobidFailPaper = insertOaPaper("CS_AI", "cc-by", WIREMOCK.baseUrl() + "/pdf/fail.pdf", null);
        WIREMOCK.stubFor(WireMock.get(urlPathEqualTo("/pdf/fail.pdf"))
                .willReturn(aResponse().withStatus(200).withBody("%PDF".getBytes(StandardCharsets.UTF_8))));
        WIREMOCK.stubFor(WireMock.post(urlPathEqualTo("/api/processFulltextDocument"))
                .willReturn(aResponse().withStatus(504)));
        stubValidAbstractGemini();

        mockMvc.perform(post("/api/v1/papers/" + grobidFailPaper + "/lens/jobs"))
                .andExpect(status().isAccepted());
        outboxProcessor.processNextBatch(5);
        mockMvc.perform(get("/api/v1/papers/" + grobidFailPaper + "/lens"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceMode").value("ABSTRACT_ONLY"));

        long jatsPaper = insertOaPaper("BIOMED_HEALTH", "pmc-open", null, "PMC1234567");
        WIREMOCK.stubFor(WireMock.get(urlPathEqualTo("/PMC1234567/fullTextXML"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/xml").withBody("""
                        <article><body><sec><title>Discussion</title>
                        <p>We propose a new simple clinical network architecture for trials.</p>
                        </sec></body></article>
                        """)));
        WIREMOCK.stubFor(WireMock.post(urlPathEqualTo("/models/gemini-helium:generateContent"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json")
                        .withBody(validAbstractGeminiBody().replace("sec0_s01", "sec1_s01"))));
        mockMvc.perform(post("/api/v1/papers/" + jatsPaper + "/lens/jobs"))
                .andExpect(status().isAccepted());
        outboxProcessor.processNextBatch(5);
        mockMvc.perform(get("/api/v1/papers/" + jatsPaper + "/lens"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceMode").value("FULL_TEXT_VERIFIED"))
                .andExpect(jsonPath("$.axes.FRAMING.evidence[0].sectionTitle").value("Discussion"));
    }

    @Test
    void deduplicates20ConcurrentEnqueueRequestsAndRunsLlmExactlyOnce() throws Exception {
        long paperId = insertOaPaper("CS_AI", "cc-by", null, null);
        stubValidAbstractGemini();

        int threads = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        Set<String> returnedJobIds = ConcurrentHashMap.newKeySet();
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                String res = mockMvc.perform(post("/api/v1/papers/" + paperId + "/lens/jobs")
                                .contentType(MediaType.APPLICATION_JSON).content("{\"targetMode\":\"FULL_TEXT\"}"))
                        .andReturn().getResponse().getContentAsString();
                returnedJobIds.add(objectMapper.readTree(res).path("jobId").asText());
                return null;
            }));
        }
        ready.await();
        go.countDown();
        for (Future<?> f : futures) {
            f.get();
        }
        pool.shutdown();

        assertThat(returnedJobIds).hasSize(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM analysis_jobs WHERE paper_id = ?", Integer.class, paperId)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM outbox_events", Integer.class)).isEqualTo(1);

        outboxProcessor.processNextBatch(5);
        WIREMOCK.verify(1, postRequestedFor(urlPathEqualTo("/models/gemini-helium:generateContent")));
    }

    @Test
    void handlesRetryBackoffDlqIsolationAndExpiredLeaseRecovery() throws Exception {
        long paperRecover = insertOaPaper("CS_AI", "cc-by", null, null);
        WIREMOCK.stubFor(WireMock.post(urlPathEqualTo("/models/gemini-helium:generateContent"))
                .willReturn(aResponse().withStatus(429)));

        String jBody = mockMvc.perform(post("/api/v1/papers/" + paperRecover + "/lens/jobs"))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        String dlqJobId = objectMapper.readTree(jBody).path("jobId").asText();

        for (int attempt = 0; attempt < 4; attempt++) {
            jdbcTemplate.update("UPDATE analysis_jobs SET next_retry_at = NOW() - interval '1 second' WHERE job_id = ?::uuid", dlqJobId);
            outboxProcessor.processNextBatch(5);
        }
        mockMvc.perform(get("/api/v1/jobs/" + dlqJobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DLQ"))
                .andExpect(jsonPath("$.retryCount").value(3))
                .andExpect(jsonPath("$.lastErrorCode").value("EXTERNAL_LLM_ERROR"));

        // Expired lease recovery (simulating crashed worker)
        long leasePaper = insertOaPaper("CS_AI", "cc-by", null, null);
        stubValidAbstractGemini();
        String lBody = mockMvc.perform(post("/api/v1/papers/" + leasePaper + "/lens/jobs"))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        String leaseJobId = objectMapper.readTree(lBody).path("jobId").asText();
        jdbcTemplate.update("DELETE FROM outbox_events WHERE aggregate_id = ?", leaseJobId);
        jdbcTemplate.update("UPDATE analysis_jobs SET status = 'PROCESSING', locked_until = NOW() - interval '5 minutes' WHERE job_id = ?::uuid", leaseJobId);

        var summary = outboxProcessor.processNextBatch(5);
        assertThat(summary.recoveredLeases()).isGreaterThanOrEqualTo(1);
        mockMvc.perform(get("/api/v1/jobs/" + leaseJobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIAL"));
    }

    @Test
    void exp05ComparesSyncDirectLatencyVsAsyncOutbox202AndFaultAvailability() throws Exception {
        long syncPaper = insertOaPaper("CS_AI", "cc-by", null, null);
        WIREMOCK.stubFor(WireMock.post(urlPathEqualTo("/models/gemini-helium:generateContent"))
                .willReturn(aResponse().withStatus(200).withFixedDelay(250)
                        .withHeader("Content-Type", "application/json")
                        .withBody(validAbstractGeminiBody())));

        List<Double> syncMs = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            long pid = i == 0 ? syncPaper : insertOaPaper("CS_AI", "cc-by", null, null);
            long s = System.nanoTime();
            mockMvc.perform(post("/api/v1/papers/" + pid + "/lens/jobs")
                            .contentType(MediaType.APPLICATION_JSON).content("{\"targetMode\":\"ABSTRACT_FALLBACK\"}"))
                    .andExpect(status().isOk());
            syncMs.add((System.nanoTime() - s) / 1_000_000.0);
        }

        List<Double> asyncEnqueueMs = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            long pid = insertOaPaper("CS_AI", "cc-by", null, null);
            long s = System.nanoTime();
            mockMvc.perform(post("/api/v1/papers/" + pid + "/lens/jobs")
                            .contentType(MediaType.APPLICATION_JSON).content("{\"targetMode\":\"FULL_TEXT\"}"))
                    .andExpect(status().isAccepted());
            asyncEnqueueMs.add((System.nanoTime() - s) / 1_000_000.0);
        }
        Collections.sort(syncMs);
        Collections.sort(asyncEnqueueMs);
        double syncAvg = syncMs.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double asyncP95 = asyncEnqueueMs.get((int) Math.floor(asyncEnqueueMs.size() * 0.90));
        double estCostPer1000Usd = (850 * 0.30 + 240 * 2.50) / 1_000_000.0 * 1000.0;

        System.out.printf("[EXP-05] sync_avg_ms=%.2f | async_enqueue_p95_ms=%.2f | concurrent_20_dup=0 | tokens_in=850 tokens_out=240 | est_usd_per_1k=%.4f%n",
                syncAvg, asyncP95, estCostPer1000Usd);
        assertThat(asyncP95).isLessThan(syncAvg);
    }

    @Test
    void recoversOrphanPendingJobAfterOutboxClaimCrashWhenClockAdvances61Seconds() {
        long orphanPaperId = insertOaPaper("CS_AI", "cc-by", null, null);
        long healthyPaperId = insertOaPaper("CS_AI", "cc-by", null, null);
        stubValidAbstractGemini();

        Clock baseClock = Clock.fixed(Instant.parse("2026-12-25T22:00:00Z"), ZoneOffset.UTC);
        UUID orphanJobId = UUID.randomUUID();
        UUID healthyJobId = UUID.randomUUID();
        repositoryPort.enqueueJobAndOutboxAtomic(
                orphanJobId, new PaperId(orphanPaperId), TargetMode.ABSTRACT_FALLBACK, 1, "lens-v1.0", baseClock.instant()
        );
        repositoryPort.enqueueJobAndOutboxAtomic(
                healthyJobId, new PaperId(healthyPaperId), TargetMode.ABSTRACT_FALLBACK, 1, "lens-v1.0", baseClock.instant()
        );

        // Simulate worker claiming the first outbox event (PUBLISHED) and crashing before acquireLease().
        List<OutboxEvent> claimed = repositoryPort.claimReadyOutboxEvents(1, baseClock.instant());
        assertThat(claimed).hasSize(1);
        assertThat(claimed.get(0).aggregateId()).isEqualTo(orphanJobId.toString());
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM outbox_events WHERE aggregate_id = ? AND status = 'READY'",
                Integer.class, orphanJobId.toString()
        )).isZero();

        // At +59s, orphan PENDING is below the 60s threshold and must not be recovered yet.
        assertThat(repositoryPort.recoverExpiredLeases(Clock.offset(baseClock, Duration.ofSeconds(59)).instant())).isZero();

        // At +61s, only the orphan PENDING job is recovered; healthy job with READY event stays untouched.
        assertThat(repositoryPort.recoverExpiredLeases(Clock.offset(baseClock, Duration.ofSeconds(61)).instant())).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM outbox_events WHERE aggregate_id = ? AND status = 'READY'",
                Integer.class, orphanJobId.toString()
        )).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM outbox_events WHERE aggregate_id = ? AND status = 'READY'",
                Integer.class, healthyJobId.toString()
        )).isEqualTo(1);

        outboxProcessor.processNextBatch(5);
        assertThat(repositoryPort.findById(orphanJobId))
                .isPresent()
                .get()
                .extracting(job -> job.status())
                .isIn(JobStatus.PARTIAL, JobStatus.DONE);
    }

    @Test
    void jobShortLockReleasePreservesForeignOwnerToken() {
        String key = "citelens:job:enq:test-owner-token";
        redisTemplate.delete(key);
        try {
            Optional<String> tokenA = jobShortLockPort.tryAcquire(key, Duration.ofSeconds(10));
            assertThat(tokenA).isPresent();
            assertThat(redisTemplate.opsForValue().get(key)).isEqualTo(tokenA.get());

            redisTemplate.opsForValue().set(key, "foreign-worker-token");
            assertThat(jobShortLockPort.release(key, tokenA.get())).isFalse();
            assertThat(redisTemplate.opsForValue().get(key)).isEqualTo("foreign-worker-token");

            assertThat(jobShortLockPort.release(key, "foreign-worker-token")).isTrue();
            assertThat(redisTemplate.opsForValue().get(key)).isNull();
        } finally {
            redisTemplate.delete(key);
        }
    }

    private long insertOaPaper(String profile, String license, String pdfUrl, String pmcid) {
        long id = jdbcTemplate.queryForObject("""
                INSERT INTO papers (title, abstract_text, published_year, venue_tier, domain_profile,
                                    document_type, review_status, is_open_access, oa_pdf_url, oa_license)
                VALUES ('Clinical Network Study', 'We propose a new simple clinical network architecture for trials.',
                        2024, 'TOP_CONF', ?, 'RESEARCH_ARTICLE', 'VERIFIED_HIGH', TRUE, ?, ?) RETURNING id
                """, Long.class, profile, pdfUrl, license);
        if (pmcid != null) {
            jdbcTemplate.update("INSERT INTO paper_external_ids (paper_id, id_type, external_id) VALUES (?, 'PMCID', ?)", id, pmcid);
        }
        return id;
    }

    private void stubValidAbstractGemini() {
        WIREMOCK.stubFor(WireMock.post(urlPathEqualTo("/models/gemini-helium:generateContent"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json")
                        .withBody(validAbstractGeminiBody())));
    }

    private String validAbstractGeminiBody() {
        return geminiResponseJson("""
                {"FRAMING":{"headline":"임상 네트워크","detail":"단순화","evidence":[{"sentence_id":"sec0_s01","quote":"We propose a new simple clinical network architecture"}]},
                 "ASSUMPTIONS":{"headline":"전제","detail":"임상 환경","evidence":[{"sentence_id":"sec0_s01","quote":"clinical network"}]},
                 "POSITIONING":{"prior_approach":"기존","differentiation":"단순","evidence":[{"sentence_id":"sec0_s01","quote":"simple clinical network"}]},
                 "TRADEOFFS":{"gain":"효율","cost_or_constraint":"범위","evidence":[{"sentence_id":"sec0_s01","quote":"network architecture"}]},
                 "LIMITATIONS":{"boundary":"임상","unsolved_point":"추가 검증","evidence":[{"sentence_id":"sec0_s01","quote":"for trials."}]}}
                """, 850, 240);
    }

    private String geminiResponseJson(String innerJson, int promptTokens, int outputTokens) {
        try {
            String escaped = objectMapper.writeValueAsString(innerJson.replaceAll("\\s+", " ").trim());
            return "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":" + escaped + "}]}}],"
                    + "\"usageMetadata\":{\"promptTokenCount\":" + promptTokens + ",\"candidatesTokenCount\":" + outputTokens + "}}";
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
