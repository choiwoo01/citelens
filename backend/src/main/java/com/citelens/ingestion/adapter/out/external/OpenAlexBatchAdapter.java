/*
 * @citelens-id: CL-ING-AOU-002
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: AntiCorruptionAdapter
 * @citelens-role: OpenAlex 파이프 배치 조회 및 SSRF/크기 상한/중앙 Rate Limit·예산 가드 어댑터
 * @citelens-reqs: FR-102, FR-103, FR-501, NFR-03, NFR-07, NFR-09
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-002.md
 * @citelens-depends-on: CL-ING-AOU-004, CL-ING-AOU-017, CL-ING-POU-001, CL-ING-POU-004, CL-ING-POU-005, CL-PPR-DOM-011, CL-SHR-CFG-003, CL-SHR-DOM-002, CL-SHR-DOM-003, CL-SHR-DOM-004
 */
package com.citelens.ingestion.adapter.out.external;

import com.citelens.ingestion.application.port.out.AcademicBatchSourcePort;
import com.citelens.ingestion.application.port.out.ExternalBudgetGuardPort;
import com.citelens.ingestion.application.port.out.ExternalRateLimiterPort;
import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.shared.domain.SsrfUrlPolicy;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class OpenAlexBatchAdapter implements AcademicBatchSourcePort {
    private static final Logger log = LoggerFactory.getLogger(OpenAlexBatchAdapter.class);
    private static final long LIST_FILTER_COST_MICRO_USD = 100L;
    private static final String BUDGET_SOURCE_KEY = "openalex";

    private final SsrfSafeHttpClient safeHttpClient;
    private final SsrfUrlPolicy.DnsResolver dnsResolver;
    private final ObjectMapper objectMapper;
    private final CiteLensRuntimeProperties properties;
    private final ExternalBudgetGuardPort budgetGuard;
    private final ExternalRateLimiterPort rateLimiter;
    private final OpenAlexWorkMapper workMapper;

    public OpenAlexBatchAdapter(
            SsrfSafeHttpClient safeHttpClient,
            SsrfUrlPolicy.DnsResolver dnsResolver,
            ObjectMapper objectMapper,
            CiteLensRuntimeProperties properties,
            ExternalBudgetGuardPort budgetGuard,
            ExternalRateLimiterPort rateLimiter,
            OpenAlexWorkMapper workMapper
    ) {
        this.safeHttpClient = safeHttpClient;
        this.dnsResolver = dnsResolver;
        this.objectMapper = objectMapper;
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
        String joined = joinSafe(arxivIds.stream().map(id -> "10.48550/arXiv." + rejectDelimiters(id)).toList());
        return executeWorksFilter("doi:" + joined, false);
    }

    @Override
    public List<NormalizedPaperDraft> fetchByOpenAlexIds(List<String> openAlexIds) {
        if (openAlexIds == null || openAlexIds.isEmpty()) {
            return List.of();
        }
        return executeWorksFilter("openalex_id:" + joinSafe(openAlexIds), false);
    }

    @Override
    public List<NormalizedPaperDraft> fetchByDois(List<String> dois) {
        if (dois == null || dois.isEmpty()) {
            return List.of();
        }
        return executeWorksFilter("doi:" + joinSafe(dois), false);
    }

    @Override
    public Optional<NormalizedPaperDraft> fetchSingleByDoiIncludingNoise(String doi) {
        return executeWorksFilter("doi:" + rejectDelimiters(doi), true).stream().findFirst();
    }

    @Override
    public Optional<NormalizedPaperDraft> fetchSingleByArxivIncludingNoise(String arxivId) {
        return executeWorksFilter("doi:10.48550/arXiv." + rejectDelimiters(arxivId), true).stream().findFirst();
    }

    @Override
    public Optional<NormalizedPaperDraft> fetchSingleByOpenAlexIncludingNoise(String openAlexId) {
        return executeWorksFilter("openalex_id:" + rejectDelimiters(openAlexId), true).stream().findFirst();
    }

    private List<NormalizedPaperDraft> executeWorksFilter(String filterExpr, boolean includeNoise) {
        rateLimiter.acquireBlocking("openalex", 5, 200L, 5_000L);
        if (budgetGuard.consume(BUDGET_SOURCE_KEY, LIST_FILTER_COST_MICRO_USD)) {
            log.warn("OpenAlex daily budget crossed WARN threshold ({} micro-USD)",
                    budgetGuard.currentSpentMicroUsd(BUDGET_SOURCE_KEY));
        }
        var cfg = properties.academic().openalex();
        URI baseUri = URI.create(cfg.baseUrl());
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
        byte[] bytes = safeHttpClient.fetchConfiguredEndpointBytes(
                uri, baseUri, SsrfSafeHttpClient.MAX_METADATA_BYTES,
                properties.academic().resolvePoliteUserAgent(), dnsResolver
        );
        try {
            JsonNode root = objectMapper.readTree(bytes);
            if (root == null || !root.path("results").isArray()) {
                return List.of();
            }
            List<NormalizedPaperDraft> drafts = new ArrayList<>();
            for (JsonNode work : root.path("results")) {
                NormalizedPaperDraft draft = workMapper.mapWork(work, includeNoise);
                if (draft != null) {
                    drafts.add(draft);
                }
            }
            return drafts;
        } catch (IOException ex) {
            throw new DomainException(ErrorCode.EXTERNAL_SOURCE_ERROR, "Invalid JSON from OpenAlex", ex);
        }
    }

    private String joinSafe(List<String> values) {
        return String.join("|", values.stream().map(this::rejectDelimiters).toList());
    }

    private String rejectDelimiters(String raw) {
        if (raw == null || raw.isBlank() || raw.indexOf('|') >= 0 || raw.indexOf(',') >= 0) {
            throw new DomainException(ErrorCode.INVALID_REQUEST, "Invalid delimiter in academic identifier");
        }
        return raw.trim();
    }
}
