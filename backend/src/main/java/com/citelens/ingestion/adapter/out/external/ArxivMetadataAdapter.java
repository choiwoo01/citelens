/*
 * @citelens-id: CL-ING-AOU-003
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: RateLimitedAdapter
 * @citelens-role: arXiv Atom XML 조회 어댑터(SSRF 안전 클라이언트·5MB 상한·중앙 Rate Limiter 3.1초·Bulkhead)
 * @citelens-reqs: FR-102, FR-103, FR-501, NFR-09
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-003.md
 * @citelens-depends-on: CL-ING-AOU-017, CL-ING-AOU-018, CL-ING-POU-004, CL-ING-POU-009, CL-PPR-DOM-002, CL-PPR-DOM-011, CL-SHR-CFG-003, CL-SHR-DOM-004
 */
package com.citelens.ingestion.adapter.out.external;

import com.citelens.ingestion.application.port.out.ArxivFallbackSourcePort;
import com.citelens.ingestion.application.port.out.ExternalRateLimiterPort;
import com.citelens.paper.domain.ArxivId;
import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.SsrfUrlPolicy;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class ArxivMetadataAdapter implements ArxivFallbackSourcePort {
    private static final long MIN_INTERVAL_MS = 3_100L;
    private final SsrfSafeHttpClient safeHttpClient;
    private final SsrfUrlPolicy.DnsResolver dnsResolver;
    private final CiteLensRuntimeProperties properties;
    private final ExternalRateLimiterPort rateLimiter;
    private final ArxivAtomDraftParser draftParser;
    private final Bulkhead bulkhead;

    public ArxivMetadataAdapter(
            SsrfSafeHttpClient safeHttpClient,
            SsrfUrlPolicy.DnsResolver dnsResolver,
            CiteLensRuntimeProperties properties,
            ExternalRateLimiterPort rateLimiter,
            ArxivAtomDraftParser draftParser
    ) {
        this.safeHttpClient = safeHttpClient;
        this.dnsResolver = dnsResolver;
        this.properties = properties;
        this.rateLimiter = rateLimiter;
        this.draftParser = draftParser;
        this.bulkhead = Bulkhead.of("arxiv", BulkheadConfig.custom()
                .maxConcurrentCalls(1)
                .maxWaitDuration(Duration.ofSeconds(5))
                .build());
    }

    @Override
    public Optional<NormalizedPaperDraft> fetchDraftByArxivId(String rawArxivId) {
        return fetchAtomXml(rawArxivId).flatMap(xml -> draftParser.parse(xml, rawArxivId));
    }

    public Optional<String> fetchAtomXml(String rawArxivId) {
        ArxivId normalized = ArxivId.parse(rawArxivId);
        return bulkhead.executeSupplier(() -> {
            rateLimiter.acquireBlocking("arxiv", 1, MIN_INTERVAL_MS, 10_000L);
            var cfg = properties.academic().arxiv();
            URI baseUri = URI.create(cfg.baseUrl());
            URI uri = UriComponentsBuilder.fromUriString(cfg.baseUrl() + "/api/query")
                    .queryParam("id_list", normalized.baseId())
                    .encode().build().toUri();
            byte[] bytes = safeHttpClient.fetchConfiguredEndpointBytes(
                    uri, baseUri, SsrfSafeHttpClient.MAX_METADATA_BYTES,
                    properties.academic().resolvePoliteUserAgent(), dnsResolver
            );
            String body = new String(bytes, StandardCharsets.UTF_8);
            return Optional.of(body).filter(s -> !s.isBlank());
        });
    }
}
