/*
 * @citelens-id: CL-ING-AOU-013
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: AntiCorruptionAdapter
 * @citelens-role: Semantic Scholar /references·/citations 인용 문맥 조회 어댑터(공유 CB/Bulkhead·외부 RateLimit)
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
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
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
            ExternalRateLimiterPort rateLimiter,
            @Qualifier("semanticScholarCircuitBreaker") CircuitBreaker circuitBreaker,
            @Qualifier("semanticScholarBulkhead") Bulkhead bulkhead
    ) {
        this.restClient = academicRestClient;
        this.properties = properties;
        this.rateLimiter = rateLimiter;
        this.circuitBreaker = circuitBreaker;
        this.bulkhead = bulkhead;
    }

    @Override
    public FetchOutcome fetchContextsForPaper(
            String s2LookupId,
            boolean includeReferences,
            boolean includeCitations
    ) {
        var cfg = properties.academic().s2();
        if (s2LookupId == null || s2LookupId.isBlank() || cfg == null || !cfg.enabled()
                || cfg.apiKey() == null || cfg.apiKey().isBlank()) {
            return new FetchOutcome(List.of(), false);
        }
        List<ExternalEdgeContext> collected = new ArrayList<>();
        boolean partialFailure = false;
        if (includeReferences) {
            EndpointResult ref = fetchEndpoint(cfg, s2LookupId.trim(), "references", REF_FIELDS, "citedPaper", true);
            collected.addAll(ref.items());
            partialFailure |= ref.failed();
        }
        if (includeCitations) {
            EndpointResult cit = fetchEndpoint(cfg, s2LookupId.trim(), "citations", CIT_FIELDS, "citingPaper", false);
            collected.addAll(cit.items());
            partialFailure |= cit.failed();
        }
        return new FetchOutcome(collected, partialFailure);
    }

    private EndpointResult fetchEndpoint(
            CiteLensRuntimeProperties.SemanticScholar cfg,
            String lookupId,
            String relation,
            String fields,
            String peerNodeKey,
            boolean citingIsTarget
    ) {
        try {
            // Acquire distributed rate-limit token outside Bulkhead/CircuitBreaker so local wait timeouts do not trip CB.
            rateLimiter.acquireBlocking("s2", 1, Math.max(cfg.minIntervalMs(), 100L), 5_000L);
            String baseUrl = cfg.baseUrl().replaceAll("/+$", "");
            JsonNode root = bulkhead.executeSupplier(() -> circuitBreaker.executeSupplier(() -> restClient.get()
                    .uri(baseUrl + "/graph/v1/paper/{id}/" + relation + "?fields={fields}&limit={limit}",
                            lookupId, fields, DEFAULT_LIMIT)
                    .header("x-api-key", cfg.apiKey().trim())
                    .header("User-Agent", properties.academic().resolvePoliteUserAgent())
                    .retrieve()
                    .body(JsonNode.class)));
            return new EndpointResult(parseItems(root, peerNodeKey, citingIsTarget), false);
        } catch (RuntimeException ex) {
            log.warn("S2 {} context fetch skipped for id={} due to {}",
                    relation, lookupId, ex.getClass().getSimpleName());
            return new EndpointResult(List.of(), true);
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

    private record EndpointResult(List<ExternalEdgeContext> items, boolean failed) {}
}
