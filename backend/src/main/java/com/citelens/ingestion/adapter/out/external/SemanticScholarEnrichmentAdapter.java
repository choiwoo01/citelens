/*
 * @citelens-id: CL-ING-AOU-011
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: StrategyEnricherAdapter
 * @citelens-role: Semantic Scholar Batch API(x-api-key·1 RPS Lua·Bulkhead·CircuitBreaker) 영향력 인용·OA PDF 보강 어댑터
 * @citelens-reqs: FR-102, FR-301, FR-501, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-011.md
 * @citelens-depends-on: CL-ING-POU-003, CL-ING-POU-004, CL-PPR-DOM-003, CL-PPR-DOM-011, CL-PPR-DOM-012, CL-SHR-CFG-003
 */
package com.citelens.ingestion.adapter.out.external;

import com.citelens.ingestion.application.port.out.ExternalRateLimiterPort;
import com.citelens.ingestion.application.port.out.PaperEnrichmentPort;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.ExternalIdType;
import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.fasterxml.jackson.databind.JsonNode;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class SemanticScholarEnrichmentAdapter implements PaperEnrichmentPort {
    private static final Logger log = LoggerFactory.getLogger(SemanticScholarEnrichmentAdapter.class);
    private static final int BATCH_CHUNK_SIZE = 100;
    private static final String BATCH_FIELDS = "paperId,citationCount,influentialCitationCount,openAccessPdf";

    private final RestClient restClient;
    private final CiteLensRuntimeProperties properties;
    private final ExternalRateLimiterPort rateLimiter;
    private final CircuitBreaker circuitBreaker;
    private final Bulkhead bulkhead;

    public SemanticScholarEnrichmentAdapter(
            RestClient academicRestClient,
            CiteLensRuntimeProperties properties,
            ExternalRateLimiterPort rateLimiter
    ) {
        this.restClient = academicRestClient;
        this.properties = properties;
        this.rateLimiter = rateLimiter;
        this.circuitBreaker = CircuitBreaker.of("semanticScholar", CircuitBreakerConfig.custom()
                .slidingWindowSize(10)
                .failureRateThreshold(50.0f)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .build());
        this.bulkhead = Bulkhead.of("semanticScholar", BulkheadConfig.custom()
                .maxConcurrentCalls(1)
                .maxWaitDuration(Duration.ofSeconds(3))
                .build());
    }

    @Override
    public String adapterName() {
        return "semantic-scholar-batch-spoke";
    }

    @Override
    public boolean supports(DomainProfile profile) {
        return true;
    }

    @Override
    public List<NormalizedPaperDraft> enrichBatch(List<NormalizedPaperDraft> drafts) {
        var cfg = properties.academic().s2();
        if (drafts == null || drafts.isEmpty() || cfg == null || !cfg.enabled()
                || cfg.apiKey() == null || cfg.apiKey().isBlank()) {
            log.debug("S2 enrichment disabled or S2_API_KEY blank — skipping");
            return drafts == null ? List.of() : drafts;
        }
        List<NormalizedPaperDraft> result = new ArrayList<>(drafts);
        List<Integer> eligibleIndices = new ArrayList<>();
        List<String> lookupIds = new ArrayList<>();
        for (int i = 0; i < result.size(); i++) {
            String lookupId = resolveLookupId(result.get(i));
            if (lookupId != null) {
                eligibleIndices.add(i);
                lookupIds.add(lookupId);
            }
        }
        for (int start = 0; start < lookupIds.size(); start += BATCH_CHUNK_SIZE) {
            int end = Math.min(start + BATCH_CHUNK_SIZE, lookupIds.size());
            enrichChunk(result, eligibleIndices.subList(start, end), lookupIds.subList(start, end), cfg);
        }
        return List.copyOf(result);
    }

    private void enrichChunk(
            List<NormalizedPaperDraft> result,
            List<Integer> indices,
            List<String> chunkIds,
            CiteLensRuntimeProperties.SemanticScholar cfg
    ) {
        try {
            JsonNode response = bulkhead.executeSupplier(() -> circuitBreaker.executeSupplier(() -> {
                rateLimiter.acquireBlocking("s2", 1, Math.max(cfg.minIntervalMs(), 100L), 5_000L);
                return restClient.post()
                        .uri(cfg.baseUrl() + "/graph/v1/paper/batch?fields={fields}", BATCH_FIELDS)
                        .header("x-api-key", cfg.apiKey().trim())
                        .header("User-Agent", properties.academic().resolvePoliteUserAgent())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("ids", chunkIds))
                        .retrieve()
                        .body(JsonNode.class);
            }));
            applyChunkResponse(result, indices, response);
        } catch (RuntimeException ex) {
            log.warn("Semantic Scholar batch enrichment skipped for chunkSize={} due to {}",
                    chunkIds.size(), ex.getClass().getSimpleName());
        }
    }

    private void applyChunkResponse(
            List<NormalizedPaperDraft> result,
            List<Integer> indices,
            JsonNode response
    ) {
        if (response == null || !response.isArray()) {
            return;
        }
        int limit = Math.min(indices.size(), response.size());
        for (int j = 0; j < limit; j++) {
            JsonNode node = response.get(j);
            if (node == null || node.isNull() || !node.isObject()) {
                continue;
            }
            int targetIdx = indices.get(j);
            result.set(targetIdx, mergeDraft(result.get(targetIdx), node));
        }
    }

    private NormalizedPaperDraft mergeDraft(NormalizedPaperDraft draft, JsonNode node) {
        Map<ExternalIdType, String> mergedIds = new EnumMap<>(draft.externalIds());
        String s2PaperId = node.path("paperId").asText("").trim();
        if (!s2PaperId.isEmpty()) {
            mergedIds.put(ExternalIdType.S2, s2PaperId);
        }
        int citationCount = Math.max(draft.citationCount(), node.path("citationCount").asInt(0));
        int influentialCount = Math.max(
                draft.influentialCitationCount(),
                node.path("influentialCitationCount").asInt(0)
        );
        String oaPdfUrl = draft.oaPdfUrl();
        boolean isOpenAccess = draft.isOpenAccess();
        if (oaPdfUrl == null || oaPdfUrl.isBlank()) {
            String candidateUrl = node.path("openAccessPdf").path("url").asText("").trim();
            if (!candidateUrl.isEmpty()) {
                oaPdfUrl = candidateUrl;
                isOpenAccess = true;
            }
        }
        return new NormalizedPaperDraft(
                draft.title(), draft.abstractText(), draft.publishedDate(), draft.publishedYear(),
                draft.arxivVersion(), draft.venueRaw(), draft.venueTier(), draft.categories(),
                draft.hasCode(), draft.primaryRepoUrl(), isOpenAccess, oaPdfUrl, draft.oaLicense(),
                citationCount, influentialCount, draft.citationAcceleration(),
                mergedIds, draft.referencedOpenAlexIds(), draft.integrity()
        );
    }

    private String resolveLookupId(NormalizedPaperDraft draft) {
        String doi = draft.externalIds().get(ExternalIdType.DOI);
        if (doi != null && !doi.isBlank()) {
            return "DOI:" + doi.trim();
        }
        String arxiv = draft.externalIds().get(ExternalIdType.ARXIV);
        if (arxiv != null && !arxiv.isBlank()) {
            return "ARXIV:" + arxiv.trim();
        }
        return null;
    }
}
