/*
 * @citelens-id: CL-ING-AOU-003
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: RateLimitedAdapter
 * @citelens-role: arXiv Atom XML 조회 어댑터(중앙 Lua Rate Limiter 3.1초 + Bulkhead 단일 동시성)
 * @citelens-reqs: FR-102, FR-501
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-003.md
 * @citelens-depends-on: CL-ING-POU-004, CL-PPR-DOM-002, CL-SHR-CFG-003
 */
package com.citelens.ingestion.adapter.out.external;

import com.citelens.ingestion.application.port.out.ExternalRateLimiterPort;
import com.citelens.paper.domain.ArxivId;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import java.time.Duration;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ArxivMetadataAdapter {
    private static final long MIN_INTERVAL_MS = 3_100L;
    private final RestClient restClient;
    private final CiteLensRuntimeProperties properties;
    private final ExternalRateLimiterPort rateLimiter;
    private final Bulkhead bulkhead;

    public ArxivMetadataAdapter(
            RestClient academicRestClient,
            CiteLensRuntimeProperties properties,
            ExternalRateLimiterPort rateLimiter
    ) {
        this.restClient = academicRestClient;
        this.properties = properties;
        this.rateLimiter = rateLimiter;
        this.bulkhead = Bulkhead.of("arxiv", BulkheadConfig.custom()
                .maxConcurrentCalls(1)
                .maxWaitDuration(Duration.ofSeconds(5))
                .build());
    }

    public Optional<String> fetchAtomXml(String rawArxivId) {
        ArxivId normalized = ArxivId.parse(rawArxivId);
        return bulkhead.executeSupplier(() -> {
            rateLimiter.acquireBlocking("arxiv", 1, MIN_INTERVAL_MS, 10_000L);
            var cfg = properties.academic().arxiv();
            String body = restClient.get()
                    .uri(cfg.baseUrl() + "/api/query?id_list={id}", normalized.baseId())
                    .header("User-Agent", properties.academic().resolvePoliteUserAgent())
                    .retrieve()
                    .body(String.class);
            return Optional.ofNullable(body).filter(s -> !s.isBlank());
        });
    }
}
