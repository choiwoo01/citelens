/*
 * @citelens-id: CL-ING-AOU-002
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: AntiCorruptionAdapter
 * @citelens-role: OpenAlex 파이프 배치 조회 및 중앙 Rate Limit·예산 가드 기반 정규화 어댑터
 * @citelens-reqs: FR-102, FR-501, NFR-03, NFR-07
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-002.md
 * @citelens-depends-on: CL-ING-AOU-004, CL-ING-POU-001, CL-ING-POU-004, CL-ING-POU-005, CL-PPR-DOM-011, CL-SHR-CFG-003, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.ingestion.adapter.out.external;

import com.citelens.ingestion.application.port.out.AcademicBatchSourcePort;
import com.citelens.ingestion.application.port.out.ExternalBudgetGuardPort;
import com.citelens.ingestion.application.port.out.ExternalRateLimiterPort;
import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class OpenAlexBatchAdapter implements AcademicBatchSourcePort {
    private static final Logger log = LoggerFactory.getLogger(OpenAlexBatchAdapter.class);
    private static final long LIST_FILTER_COST_MICRO_USD = 100L;
    private static final String BUDGET_SOURCE_KEY = "openalex";

    private final RestClient restClient;
    private final CiteLensRuntimeProperties properties;
    private final ExternalBudgetGuardPort budgetGuard;
    private final ExternalRateLimiterPort rateLimiter;
    private final OpenAlexWorkMapper workMapper;

    public OpenAlexBatchAdapter(
            RestClient academicRestClient,
            CiteLensRuntimeProperties properties,
            ExternalBudgetGuardPort budgetGuard,
            ExternalRateLimiterPort rateLimiter,
            OpenAlexWorkMapper workMapper
    ) {
        this.restClient = academicRestClient;
        this.properties = properties;
        this.budgetGuard = budgetGuard;
        this.rateLimiter = rateLimiter;
        this.workMapper = workMapper;
    }

    @Override
    public List<NormalizedPaperDraft> fetchByArxivIds(List<String> arxivIds) {
        if (arxivIds == null || arxivIds.isEmpty()) {
            return List.of();
        }
        String joined = String.join("|", arxivIds.stream().map(id -> "10.48550/arXiv." + id).toList());
        return executeWorksFilter("doi:" + joined);
    }

    @Override
    public List<NormalizedPaperDraft> fetchByOpenAlexIds(List<String> openAlexIds) {
        if (openAlexIds == null || openAlexIds.isEmpty()) {
            return List.of();
        }
        return executeWorksFilter("openalex_id:" + String.join("|", openAlexIds));
    }

    @Override
    public List<NormalizedPaperDraft> fetchByDois(List<String> dois) {
        if (dois == null || dois.isEmpty()) {
            return List.of();
        }
        return executeWorksFilter("doi:" + String.join("|", dois));
    }

    private List<NormalizedPaperDraft> executeWorksFilter(String filterExpr) {
        rateLimiter.acquireBlocking("openalex", 5, 200L, 5_000L);
        if (budgetGuard.consume(BUDGET_SOURCE_KEY, LIST_FILTER_COST_MICRO_USD)) {
            log.warn("OpenAlex daily budget crossed WARN threshold ({} micro-USD)",
                    budgetGuard.currentSpentMicroUsd(BUDGET_SOURCE_KEY));
        }
        var cfg = properties.academic().openalex();
        UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromUriString(cfg.baseUrl() + "/works")
                .queryParam("filter", filterExpr)
                .queryParam("per-page", 50);
        if (cfg.mailto() != null && !cfg.mailto().isBlank()) {
            uriBuilder.queryParam("mailto", cfg.mailto().trim());
        }
        if (cfg.apiKey() != null && !cfg.apiKey().isBlank()) {
            uriBuilder.queryParam("api_key", cfg.apiKey().trim());
        }
        URI uri = uriBuilder.encode().build().toUri();
        try {
            JsonNode root = restClient.get()
                    .uri(uri)
                    .header("User-Agent", properties.academic().resolvePoliteUserAgent())
                    .retrieve()
                    .body(JsonNode.class);
            if (root == null || !root.path("results").isArray()) {
                return List.of();
            }
            List<NormalizedPaperDraft> drafts = new ArrayList<>();
            for (JsonNode work : root.path("results")) {
                NormalizedPaperDraft draft = workMapper.mapWork(work);
                if (draft != null) {
                    drafts.add(draft);
                }
            }
            return drafts;
        } catch (RestClientException ex) {
            throw new DomainException(ErrorCode.EXTERNAL_SOURCE_ERROR, "OpenAlex batch request failed", ex);
        }
    }
}
