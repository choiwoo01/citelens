/*
 * @citelens-id: CL-ING-AOU-003
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: RateLimitedAdapter
 * @citelens-role: arXiv Atom XML 단건·소량 조회 어댑터(3.1초 간격 및 단일 동시성 준수)
 * @citelens-reqs: FR-102, FR-501
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-003.md
 * @citelens-depends-on: CL-PPR-DOM-002, CL-SHR-CFG-003
 */
package com.citelens.ingestion.adapter.out.external;

import com.citelens.paper.domain.ArxivId;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ArxivMetadataAdapter {
    private static final long MIN_INTERVAL_MS = 3_100L;
    private final RestClient restClient;
    private final CiteLensRuntimeProperties properties;
    private final AtomicLong lastCallEpochMs = new AtomicLong(0L);

    public ArxivMetadataAdapter(RestClient academicRestClient, CiteLensRuntimeProperties properties) {
        this.restClient = academicRestClient;
        this.properties = properties;
    }

    public synchronized Optional<String> fetchAtomXml(String rawArxivId) {
        ArxivId normalized = ArxivId.parse(rawArxivId);
        enforceRateLimit();
        var cfg = properties.academic().arxiv();
        String body = restClient.get()
                .uri(cfg.baseUrl() + "/api/query?id_list={id}", normalized.baseId())
                .header("User-Agent", cfg.userAgent())
                .retrieve()
                .body(String.class);
        return Optional.ofNullable(body).filter(s -> !s.isBlank());
    }

    private void enforceRateLimit() {
        long now = System.currentTimeMillis();
        long wait = (lastCallEpochMs.get() + MIN_INTERVAL_MS) - now;
        if (wait > 0L) {
            try {
                Thread.sleep(wait);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
        lastCallEpochMs.set(System.currentTimeMillis());
    }
}
