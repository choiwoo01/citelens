package com.citelens.ingestion;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.citelens.ingestion.adapter.out.external.DblpEnrichmentAdapter;
import com.citelens.ingestion.application.port.out.ExternalRateLimiterPort;
import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.ExternalIdType;
import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.paper.domain.PaperIntegrityMetadata;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.TrustSignals;
import com.citelens.paper.domain.VenueTier;
import com.citelens.support.AbstractIntegrationTest;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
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
