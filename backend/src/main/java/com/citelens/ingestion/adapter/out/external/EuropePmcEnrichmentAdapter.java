/*
 * @citelens-id: CL-ING-AOU-010
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: StrategyEnricherAdapter
 * @citelens-role: Europe PMC BIOMED_HEALTH Spoke 플러그인(PMID/PMCID·MeSH·출판유형·OA JATS 보강)
 * @citelens-reqs: FR-102, FR-501, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-010.md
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
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import java.time.Duration;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class EuropePmcEnrichmentAdapter implements PaperEnrichmentPort {
    private static final Logger log = LoggerFactory.getLogger(EuropePmcEnrichmentAdapter.class);

    private final RestClient restClient;
    private final CiteLensRuntimeProperties properties;
    private final ExternalRateLimiterPort rateLimiter;
    private final PeerReviewStatusClassifier statusClassifier;
    private final CircuitBreaker circuitBreaker;
    private final Bulkhead bulkhead;

    public EuropePmcEnrichmentAdapter(
            RestClient academicRestClient,
            CiteLensRuntimeProperties properties,
            ExternalRateLimiterPort rateLimiter,
            PeerReviewStatusClassifier statusClassifier
    ) {
        this.restClient = academicRestClient;
        this.properties = properties;
        this.rateLimiter = rateLimiter;
        this.statusClassifier = statusClassifier;
        this.circuitBreaker = CircuitBreaker.of("europePmc", CircuitBreakerConfig.custom()
                .slidingWindowSize(10).failureRateThreshold(50.0f)
                .waitDurationInOpenState(Duration.ofSeconds(30)).build());
        this.bulkhead = Bulkhead.of("europePmc", BulkheadConfig.custom()
                .maxConcurrentCalls(2).maxWaitDuration(Duration.ofSeconds(3)).build());
    }

    @Override
    public String adapterName() {
        return "europe-pmc-biomed-spoke";
    }

    @Override
    public boolean supports(DomainProfile profile) {
        return profile == DomainProfile.BIOMED_HEALTH;
    }

    @Override
    public List<NormalizedPaperDraft> enrichBatch(List<NormalizedPaperDraft> drafts) {
        var cfg = properties.academic().europePmc();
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
        var cfg = properties.academic().europePmc();
        try {
            return bulkhead.executeSupplier(() -> circuitBreaker.executeSupplier(() -> {
                rateLimiter.acquireBlocking("europepmc", 1, Math.max(cfg.minIntervalMs(), 50L), 5_000L);
                JsonNode root = restClient.get()
                        .uri(cfg.baseUrl() + "/search?query=DOI:\"{doi}\"&format=json&resultType=core", doi)
                        .header("User-Agent", properties.academic().resolvePoliteUserAgent())
                        .retrieve()
                        .body(JsonNode.class);
                return applyEuropePmcMatch(draft, root);
            }));
        } catch (RuntimeException ex) {
            log.warn("Europe PMC enrichment skipped for doi={} due to {}", doi, ex.getClass().getSimpleName());
            return draft;
        }
    }

    private NormalizedPaperDraft applyEuropePmcMatch(NormalizedPaperDraft draft, JsonNode root) {
        if (root == null) {
            return draft;
        }
        JsonNode results = root.path("resultList").path("result");
        if (!results.isArray() || results.isEmpty()) {
            return draft;
        }
        JsonNode hit = results.get(0);
        Map<ExternalIdType, String> mergedIds = new EnumMap<>(draft.externalIds());
        String pmid = hit.path("pmid").asText("").trim();
        String pmcid = hit.path("pmcid").asText("").trim();
        if (!pmid.isEmpty()) {
            mergedIds.put(ExternalIdType.PMID, pmid);
        }
        if (!pmcid.isEmpty()) {
            mergedIds.put(ExternalIdType.PMCID, pmcid);
        }

        PaperIntegrityMetadata meta = draft.integrity();
        Set<String> mergedTopics = new LinkedHashSet<>(meta.topics());
        for (JsonNode mh : hit.path("meshHeadingList").path("meshHeading")) {
            String desc = mh.path("descriptorName").asText("").trim();
            if (!desc.isEmpty()) {
                mergedTopics.add(desc);
            }
        }
        boolean retracted = false;
        for (JsonNode pt : hit.path("pubTypeList").path("pubType")) {
            String val = pt.asText("").trim();
            if (!val.isEmpty()) {
                String lower = val.toLowerCase(Locale.ROOT);
                if (lower.contains("retracted publication")) {
                    retracted = true;
                } else if (lower.contains("clinical trial") || lower.contains("systematic review")) {
                    mergedTopics.add(val);
                }
            }
        }
        TrustSignals cur = meta.trustSignals();
        TrustSignals updatedSignals = new TrustSignals(
                cur.hasPublishedLocation(), cur.hasAcceptedLocation(), cur.dblpVerified(), cur.isInDoaj(),
                cur.isCwtsCore(), cur.coreRank(), cur.isWorkshop(), cur.sourceType(), cur.openAlexType(),
                cur.openAlexRetracted() || retracted, cur.retractionWatchNature()
        );
        var cls = statusClassifier.classify(draft.venueTier(), updatedSignals);
        PaperIntegrityMetadata updatedMeta = new PaperIntegrityMetadata(
                meta.domainProfile(), meta.primaryField(), meta.primarySubfield(),
                List.copyOf(mergedTopics), cls.documentType(), cls.reviewStatus(),
                retracted ? "Europe PMC Retracted Publication" : meta.retractionReason(),
                meta.retractionNoticeDoi(), meta.fwci(), meta.citedByPercentile(), updatedSignals
        );
        boolean isOa = draft.isOpenAccess() || "Y".equalsIgnoreCase(hit.path("isOpenAccess").asText(""));
        String oaLicense = (draft.oaLicense() == null || draft.oaLicense().isBlank()) && !pmcid.isEmpty() && isOa
                ? "pmc-open" : draft.oaLicense();
        return new NormalizedPaperDraft(
                draft.title(), draft.abstractText(), draft.publishedDate(), draft.publishedYear(),
                draft.arxivVersion(), draft.venueRaw(), draft.venueTier(), draft.categories(),
                draft.hasCode(), draft.primaryRepoUrl(), isOa, draft.oaPdfUrl(), oaLicense,
                draft.citationCount(), draft.influentialCitationCount(), draft.citationAcceleration(),
                mergedIds, draft.referencedOpenAlexIds(), updatedMeta
        );
    }
}
