/*
 * @citelens-id: CL-ING-AOU-013
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: AntiCorruptionAdapter
 * @citelens-role: Semantic Scholar /references·/citations 인용 문맥 조회 어댑터(1 RPS Lua·Bulkhead·CircuitBreaker)
 * @citelens-reqs: FR-303, FR-501, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-013.md
 * @citelens-depends-on: CL-ING-POU-004, CL-ING-POU-006, CL-SHR-CFG-003
 */
package com.citelens.ingestion.adapter.out.external;

import com.citelens.ingestion.application.port.out.CitationContextSourcePort;
import com.citelens.ingestion.application.port.out.ExternalRateLimiterPort;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.fasterxml.jackson.databind.JsonNode;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class SemanticScholarCitationContextAdapter implements CitationContextSourcePort {
    private static final Logger log = LoggerFactory.getLogger(SemanticScholarCitationContextAdapter.class);
    private static final int DEFAULT_LIMIT = 50;
    private static final String REF_FIELDS = "contexts,intents,isInfluential,citedPaper.paperId,citedPaper.externalIds";
    private static final String CIT_FIELDS = "contexts,intents,isInfluential,citingPaper.paperId,citingPaper.externalIds";

    private final RestClient restClient;
    private final CiteLensRuntimeProperties properties;
    private final ExternalRateLimiterPort rateLimiter;
    private final CircuitBreaker circuitBreaker;
    private final Bulkhead bulkhead;

    public SemanticScholarCitationContextAdapter(
            RestClient academicRestClient,
            CiteLensRuntimeProperties properties,
            ExternalRateLimiterPort rateLimiter
    ) {
        this.restClient = academicRestClient;
        this.properties = properties;
        this.rateLimiter = rateLimiter;
        this.circuitBreaker = CircuitBreaker.of("semanticScholarContexts", CircuitBreakerConfig.custom()
                .slidingWindowSize(10)
                .failureRateThreshold(50.0f)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .build());
        this.bulkhead = Bulkhead.of("semanticScholarContexts", BulkheadConfig.custom()
                .maxConcurrentCalls(1)
                .maxWaitDuration(Duration.ofSeconds(3))
                .build());
    }

    @Override
    public List<ExternalEdgeContext> fetchContextsForPaper(
            String s2LookupId,
            boolean includeReferences,
            boolean includeCitations
    ) {
        var cfg = properties.academic().s2();
        if (s2LookupId == null || s2LookupId.isBlank() || cfg == null || !cfg.enabled()
                || cfg.apiKey() == null || cfg.apiKey().isBlank()) {
            return List.of();
        }
        List<ExternalEdgeContext> collected = new ArrayList<>();
        if (includeReferences) {
            collected.addAll(fetchEndpoint(cfg, s2LookupId.trim(), "references", REF_FIELDS, "citedPaper", true));
        }
        if (includeCitations) {
            collected.addAll(fetchEndpoint(cfg, s2LookupId.trim(), "citations", CIT_FIELDS, "citingPaper", false));
        }
        return List.copyOf(collected);
    }

    private List<ExternalEdgeContext> fetchEndpoint(
            CiteLensRuntimeProperties.SemanticScholar cfg,
            String lookupId,
            String relation,
            String fields,
            String peerNodeKey,
            boolean citingIsTarget
    ) {
        try {
            JsonNode root = bulkhead.executeSupplier(() -> circuitBreaker.executeSupplier(() -> {
                rateLimiter.acquireBlocking("s2", 1, Math.max(cfg.minIntervalMs(), 100L), 5_000L);
                return restClient.get()
                        .uri(cfg.baseUrl() + "/graph/v1/paper/{id}/" + relation + "?fields={fields}&limit={limit}",
                                lookupId, fields, DEFAULT_LIMIT)
                        .header("x-api-key", cfg.apiKey().trim())
                        .header("User-Agent", properties.academic().resolvePoliteUserAgent())
                        .retrieve()
                        .body(JsonNode.class);
            }));
            return parseItems(root, peerNodeKey, citingIsTarget);
        } catch (RuntimeException ex) {
            log.warn("S2 {} context fetch skipped for id={} due to {}",
                    relation, lookupId, ex.getClass().getSimpleName());
            return List.of();
        }
    }

    private List<ExternalEdgeContext> parseItems(JsonNode root, String peerNodeKey, boolean citingIsTarget) {
        if (root == null || !root.path("data").isArray()) {
            return List.of();
        }
        List<ExternalEdgeContext> out = new ArrayList<>();
        for (JsonNode item : root.path("data")) {
            JsonNode peer = item.path(peerNodeKey);
            if (!peer.isObject()) {
                continue;
            }
            String peerS2Id = blankToNull(peer.path("paperId").asText(null));
            JsonNode extIds = peer.path("externalIds");
            String peerDoi = blankToNull(extIds.path("DOI").asText(null));
            String peerArxiv = blankToNull(extIds.path("ArXiv").asText(null));
            if (peerS2Id == null && peerDoi == null && peerArxiv == null) {
                continue;
            }
            out.add(new ExternalEdgeContext(
                    peerS2Id,
                    peerDoi,
                    peerArxiv,
                    citingIsTarget,
                    item.path("isInfluential").asBoolean(false),
                    readStringArray(item.path("intents")),
                    readStringArray(item.path("contexts"))
            ));
        }
        return out;
    }

    private List<String> readStringArray(JsonNode arrayNode) {
        if (arrayNode == null || !arrayNode.isArray()) {
            return List.of();
        }
        List<String> list = new ArrayList<>(arrayNode.size());
        for (JsonNode n : arrayNode) {
            String text = blankToNull(n.asText(null));
            if (text != null) {
                list.add(text);
            }
        }
        return list;
    }

    private String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
