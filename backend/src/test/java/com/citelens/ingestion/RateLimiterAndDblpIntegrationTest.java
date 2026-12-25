package com.citelens.ingestion;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.citelens.ingestion.adapter.out.cache.RedisDailyBudgetGuardAdapter;
import com.citelens.ingestion.adapter.out.external.DblpEnrichmentAdapter;
import com.citelens.ingestion.application.port.out.ExternalRateLimiterPort;
import com.citelens.ingestion.domain.DailyBudgetTracker;
import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.ExternalIdType;
import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.paper.domain.PaperIntegrityMetadata;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.TrustSignals;
import com.citelens.paper.domain.VenueTier;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.support.AbstractIntegrationTest;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class RateLimiterAndDblpIntegrationTest extends AbstractIntegrationTest {

    static final WireMockServer WIREMOCK = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());

    static {
        WIREMOCK.start();
    }

    @DynamicPropertySource
    static void overrideDblp(DynamicPropertyRegistry registry) {
        registry.add("citelens.academic.dblp.enabled", () -> "true");
        registry.add("citelens.academic.dblp.base-url", WIREMOCK::baseUrl);
        registry.add("citelens.academic.dblp.min-interval-ms", () -> "100");
    }

    @AfterAll
    static void stopWireMock() {
        WIREMOCK.stop();
    }

    private final ExternalRateLimiterPort rateLimiter;
    private final DblpEnrichmentAdapter dblpAdapter;
    private final StringRedisTemplate redisTemplate;

    @Autowired
    RateLimiterAndDblpIntegrationTest(
            ExternalRateLimiterPort rateLimiter,
            DblpEnrichmentAdapter dblpAdapter,
            StringRedisTemplate redisTemplate
    ) {
        this.rateLimiter = rateLimiter;
        this.dblpAdapter = dblpAdapter;
        this.redisTemplate = redisTemplate;
    }

    @BeforeEach
    void reset() {
        WIREMOCK.resetAll();
        redisTemplate.delete("citelens:rl:test-burst");
        redisTemplate.delete("citelens:rl:dblp");
    }

    @Test
    void redisLuaTokenBucketStrictlyCapsConcurrentBurst() throws InterruptedException {
        int threads = 12;
        int capacity = 3;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger granted = new AtomicInteger(0);

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                ready.countDown();
                try {
                    go.await();
                    if (rateLimiter.tryAcquire("test-burst", capacity, 60_000L)) {
                        granted.incrementAndGet();
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }
        ready.await();
        go.countDown();
        done.await();
        pool.shutdownNow();

        assertThat(granted.get()).isEqualTo(capacity);
    }

    @Test
    void dblpEnrichesMainConferenceDetectsWorkshopAndDegradesOn429() {
        WIREMOCK.stubFor(get(urlPathEqualTo("/search/publ/api"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody("""
                        {
                          "result": {
                            "hits": {
                              "hit": [
                                {"info": {"doi": "10.1145/main.001", "key": "conf/kdd/Main01", "venue": "KDD"}},
                                {"info": {"doi": "10.1145/ws.002", "key": "conf/neurips/ws/Tiny02", "venue": "NeurIPS Workshop"}}
                              ]
                            }
                          }
                        }
                        """)));

        NormalizedPaperDraft main = draft("Main Paper", "10.1145/main.001", VenueTier.OTHER_VENUE);
        NormalizedPaperDraft ws = draft("Workshop Paper", "10.1145/ws.002", VenueTier.OTHER_VENUE);
        List<NormalizedPaperDraft> enriched = dblpAdapter.enrichBatch(List.of(main, ws));

        assertThat(enriched.get(0).externalIds()).containsEntry(ExternalIdType.DBLP, "conf/kdd/Main01");
        assertThat(enriched.get(0).integrity().reviewStatus()).isEqualTo(ReviewStatus.VERIFIED_HIGH);
        assertThat(enriched.get(1).externalIds()).containsEntry(ExternalIdType.DBLP, "conf/neurips/ws/Tiny02");
        assertThat(enriched.get(1).integrity().documentType()).isEqualTo(DocumentType.WORKSHOP);
        WIREMOCK.verify(2, getRequestedFor(urlPathEqualTo("/search/publ/api"))
                .withHeader("User-Agent", equalTo("CiteLens/0.1")));

        WIREMOCK.stubFor(get(urlPathEqualTo("/search/publ/api")).willReturn(aResponse().withStatus(429)));
        NormalizedPaperDraft fallbackTarget = draft("Rate Limited", "10.1145/rl.003", VenueTier.OTHER_VENUE);
        List<NormalizedPaperDraft> fallbackResult = dblpAdapter.enrichBatch(List.of(fallbackTarget));
        assertThat(fallbackResult).hasSize(1);
        assertThat(fallbackResult.get(0).title()).isEqualTo("Rate Limited");

        WIREMOCK.stubFor(get(urlPathEqualTo("/search/publ/api"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "text/html; charset=utf-8")
                        .withBody("<html><body>temporary maintenance</body></html>")));
        List<NormalizedPaperDraft> htmlResult = dblpAdapter.enrichBatch(List.of(fallbackTarget));
        assertThat(htmlResult).hasSize(1);
        assertThat(htmlResult.get(0).title()).isEqualTo("Rate Limited");
    }

    @Test
    void twoBudgetGuardInstancesShareDailyRedisKeyAndBlockHardCapAtomically() throws InterruptedException {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-26T10:00:00Z"), ZoneOffset.UTC);
        String source = "openalex_shared_test";
        String redisKey = "citelens:budget:" + source + ":20261226";
        redisTemplate.delete(redisKey);

        RedisDailyBudgetGuardAdapter guardA = new RedisDailyBudgetGuardAdapter(
                redisTemplate, fixedClock,
                new DailyBudgetTracker(fixedClock, new BigDecimal("0.80"), new BigDecimal("0.95"))
        );
        RedisDailyBudgetGuardAdapter guardB = new RedisDailyBudgetGuardAdapter(
                redisTemplate, fixedClock,
                new DailyBudgetTracker(fixedClock, new BigDecimal("0.80"), new BigDecimal("0.95"))
        );

        try {
            assertThat(guardA.consume(source, 500_000L)).isFalse();
            assertThat(guardB.currentSpentMicroUsd(source)).isEqualTo(500_000L);

            assertThat(guardB.consume(source, 350_000L)).isTrue();
            assertThat(guardA.currentSpentMicroUsd(source)).isEqualTo(850_000L);

            assertThatThrownBy(() -> guardA.consume(source, 150_000L))
                    .isInstanceOf(DomainException.class)
                    .extracting(ex -> ((DomainException) ex).errorCode())
                    .isEqualTo(ErrorCode.EXTERNAL_BUDGET_EXCEEDED);
            assertThat(redisTemplate.opsForValue().get(redisKey)).isEqualTo("850000");
            Long ttlSeconds = redisTemplate.getExpire(redisKey, TimeUnit.SECONDS);
            assertThat(ttlSeconds).isNotNull().isGreaterThan(0L).isLessThanOrEqualTo(48L * 3600L);

            int threads = 8;
            ExecutorService pool = Executors.newFixedThreadPool(threads);
            CountDownLatch ready = new CountDownLatch(threads);
            CountDownLatch go = new CountDownLatch(1);
            CountDownLatch done = new CountDownLatch(threads);
            AtomicInteger succeeded = new AtomicInteger(0);
            AtomicInteger blocked = new AtomicInteger(0);
            for (int i = 0; i < threads; i++) {
                RedisDailyBudgetGuardAdapter target = (i % 2 == 0) ? guardA : guardB;
                pool.submit(() -> {
                    ready.countDown();
                    try {
                        go.await();
                        target.consume(source, 100_000L);
                        succeeded.incrementAndGet();
                    } catch (DomainException ex) {
                        if (ex.errorCode() == ErrorCode.EXTERNAL_BUDGET_EXCEEDED) {
                            blocked.incrementAndGet();
                        }
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    } finally {
                        done.countDown();
                    }
                });
            }
            ready.await();
            go.countDown();
            done.await();
            pool.shutdownNow();

            assertThat(succeeded.get()).isEqualTo(1);
            assertThat(blocked.get()).isEqualTo(threads - 1);
            assertThat(redisTemplate.opsForValue().get(redisKey)).isEqualTo("950000");
        } finally {
            redisTemplate.delete(redisKey);
        }
    }

    @Test
    void budgetGuardFallsBackToLocalTrackerWhenRedisFails() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-26T10:00:00Z"), ZoneOffset.UTC);
        StringRedisTemplate failingRedis = new StringRedisTemplate() {
            @Override
            public <T> T execute(RedisScript<T> script, List<String> keys, Object... args) {
                throw new RedisConnectionFailureException("Simulated Redis outage");
            }

            @Override
            public ValueOperations<String, String> opsForValue() {
                throw new RedisConnectionFailureException("Simulated Redis outage");
            }
        };
        RedisDailyBudgetGuardAdapter guard = new RedisDailyBudgetGuardAdapter(
                failingRedis, fixedClock,
                new DailyBudgetTracker(fixedClock, new BigDecimal("0.80"), new BigDecimal("0.95"))
        );

        assertThat(guard.consume("openalex", 500_000L)).isFalse();
        assertThat(guard.consume("openalex", 350_000L)).isTrue();
        assertThat(guard.currentSpentMicroUsd("openalex")).isEqualTo(850_000L);
        assertThatThrownBy(() -> guard.consume("openalex", 150_000L))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(ErrorCode.EXTERNAL_BUDGET_EXCEEDED);
    }

    private NormalizedPaperDraft draft(String title, String doi, VenueTier tier) {
        PaperIntegrityMetadata meta = new PaperIntegrityMetadata(
                DomainProfile.CS_AI, "Computer Science", "AI", List.of(),
                DocumentType.RESEARCH_ARTICLE, ReviewStatus.PREPRINT, null, null, null, null, TrustSignals.empty()
        );
        return new NormalizedPaperDraft(
                title, "Abstract", LocalDate.of(2024, 1, 1), 2024, null,
                "Venue", tier, List.of("cs.LG"), false, null, true, null, "cc-by",
                10, 2, BigDecimal.ONE, Map.of(ExternalIdType.DOI, doi), List.of(), meta
        );
    }
}
