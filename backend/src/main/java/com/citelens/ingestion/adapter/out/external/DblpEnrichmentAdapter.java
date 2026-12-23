/*
 * @citelens-id: CL-ING-AOU-009
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: StrategyEnricherAdapter
 * @citelens-role: DBLP CS/AI Spoke 보강 어댑터(DOI 조회·DBLP 별칭·워크숍 분리·CircuitBreaker/Bulkhead)
 * @citelens-reqs: FR-102, FR-501, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-009.md
 * @citelens-depends-on: CL-ING-POU-003, CL-ING-POU-004, CL-PPR-DOM-003, CL-PPR-DOM-011, CL-PPR-DOM-012, CL-PPR-DOM-015, CL-PPR-DOM-016, CL-PPR-DOM-017, CL-SHR-CFG-003
 */
package com.citelens.ingestion.adapter.out.external;

import com.citelens.ingestion.application.port.out.ExternalRateLimiterPort;
import com.citelens.ingestion.application.port.out.PaperEnrichmentPort;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.ExternalIdType;
import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.paper.domain.PaperIntegrityMetadata;
import com.citelens.paper.domain.PeerReviewStatusClassifier;
import com.citelens.paper.domain.TrustSignals;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import java.time.Duration;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class DblpEnrichmentAdapter implements PaperEnrichmentPort {
    private static final Logger log = LoggerFactory.getLogger(DblpEnrichmentAdapter.class);

    private final RestClient restClient;
    private final CiteLensRuntimeProperties properties;
    private final ExternalRateLimiterPort rateLimiter;
    private final PeerReviewStatusClassifier statusClassifier;
    private final ObjectMapper objectMapper;
    private final CircuitBreaker circuitBreaker;
    private final Bulkhead bulkhead;

    public DblpEnrichmentAdapter(
            RestClient academicRestClient,
            CiteLensRuntimeProperties properties,
            ExternalRateLimiterPort rateLimiter,
            PeerReviewStatusClassifier statusClassifier,
            ObjectMapper objectMapper
    ) {
        this.restClient = academicRestClient;
        this.properties = properties;
        this.rateLimiter = rateLimiter;
        this.statusClassifier = statusClassifier;
        this.objectMapper = objectMapper;
        this.circuitBreaker = CircuitBreaker.of("dblp", CircuitBreakerConfig.custom()
                .slidingWindowSize(10)
                .failureRateThreshold(50.0f)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .build());
        this.bulkhead = Bulkhead.of("dblp", BulkheadConfig.custom()
                .maxConcurrentCalls(1)
                .maxWaitDuration(Duration.ofSeconds(3))
                .build());
    }

    @Override
    public String adapterName() {
        return "dblp-cs-spoke";
    }

    @Override
    public boolean supports(DomainProfile profile) {
        return profile == DomainProfile.CS_AI;
    }

    @Override
    public List<NormalizedPaperDraft> enrichBatch(List<NormalizedPaperDraft> drafts) {
        var cfg = properties.academic().dblp();
        if (cfg == null || !cfg.enabled()) {
            return drafts;
        }
        return drafts.stream().map(this::enrichOneSafely).toList();
    }

    private NormalizedPaperDraft enrichOneSafely(NormalizedPaperDraft draft) {
        String doi = draft.externalIds().get(ExternalIdType.DOI);
        if (doi == null || doi.isBlank()) {
            return draft;
        }
        var cfg = properties.academic().dblp();
        try {
            return bulkhead.executeSupplier(() -> circuitBreaker.executeSupplier(() -> {
                rateLimiter.acquireBlocking("dblp", 1, Math.max(cfg.minIntervalMs(), 100L), 5_000L);
                String raw = restClient.get()
                        .uri(cfg.baseUrl() + "/search/publ/api?q={doi}&format=json&h=3", doi)
                        .header("Accept", "application/json")
                        .header("User-Agent", properties.academic().resolvePoliteUserAgent())
                        .retrieve()
                        .body(String.class);
                if (raw == null || !raw.trim().startsWith("{")) {
                    log.debug("DBLP returned non-JSON body for doi={} — skipping", doi);
                    return draft;
                }
                JsonNode root;
                try {
                    root = objectMapper.readTree(raw);
                } catch (Exception parseEx) {
                    log.warn("DBLP JSON parse skipped for doi={}", doi);
                    return draft;
                }
                return applyDblpMatch(draft, doi, root);
            }));
        } catch (RuntimeException ex) {
            log.warn("DBLP enrichment skipped for doi={} due to {}", doi, ex.getClass().getSimpleName());
            return draft;
        }
    }

    private NormalizedPaperDraft applyDblpMatch(NormalizedPaperDraft draft, String targetDoi, JsonNode root) {
        if (root == null) {
            return draft;
        }
        JsonNode hits = root.path("result").path("hits").path("hit");
        if (!hits.isArray()) {
            return draft;
        }
        String normTarget = targetDoi.trim().toLowerCase(Locale.ROOT);
        for (JsonNode hit : hits) {
            JsonNode info = hit.path("info");
            String hitDoi = info.path("doi").asText("").trim().toLowerCase(Locale.ROOT);
            if (!normTarget.equals(hitDoi)) {
                continue;
            }
            String key = info.path("key").asText("").trim();
            String venue = info.path("venue").asText("").toLowerCase(Locale.ROOT);
            boolean workshop = key.contains("/ws/") || venue.contains("workshop") || venue.contains("findings");
            PaperIntegrityMetadata meta = draft.integrity();
            TrustSignals cur = meta.trustSignals();
            TrustSignals updated = new TrustSignals(
                    cur.hasPublishedLocation(), cur.hasAcceptedLocation(), true, cur.isInDoaj(), cur.isCwtsCore(),
                    cur.coreRank(), cur.isWorkshop() || workshop, cur.sourceType(), cur.openAlexType(),
                    cur.openAlexRetracted(), cur.retractionWatchNature()
            );
            var cls = statusClassifier.classify(draft.venueTier(), updated);
            Map<ExternalIdType, String> mergedIds = new EnumMap<>(draft.externalIds());
            if (!key.isEmpty()) {
                mergedIds.put(ExternalIdType.DBLP, key);
            }
            return new NormalizedPaperDraft(
                    draft.title(), draft.abstractText(), draft.publishedDate(), draft.publishedYear(),
                    draft.arxivVersion(), draft.venueRaw(), draft.venueTier(), draft.categories(),
                    draft.hasCode(), draft.primaryRepoUrl(), draft.isOpenAccess(), draft.oaPdfUrl(),
                    draft.oaLicense(), draft.citationCount(), draft.influentialCitationCount(),
                    draft.citationAcceleration(), mergedIds, draft.referencedOpenAlexIds(),
                    meta.withClassification(cls.reviewStatus(), cls.documentType(), updated,
                            meta.retractionReason(), meta.retractionNoticeDoi())
            );
        }
        return draft;
    }
}
