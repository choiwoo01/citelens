/*
 * @citelens-id: CL-ING-AOU-002
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: AntiCorruptionAdapter
 * @citelens-role: OpenAlex 파이프 배치 조회 및 예산 가드 기반 정규화 변환 어댑터
 * @citelens-reqs: FR-102, FR-501, NFR-03, NFR-07
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-002.md
 * @citelens-depends-on: CL-ING-DOM-002, CL-ING-POU-001, CL-PPR-DOM-001, CL-PPR-DOM-002, CL-PPR-DOM-003, CL-PPR-DOM-005, CL-PPR-DOM-006, CL-PPR-DOM-011, CL-SHR-CFG-003, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.ingestion.adapter.out.external;

import com.citelens.ingestion.application.port.out.AcademicBatchSourcePort;
import com.citelens.ingestion.domain.DailyBudgetTracker;
import com.citelens.paper.domain.ArxivId;
import com.citelens.paper.domain.CitationAccelerationCalculator;
import com.citelens.paper.domain.Doi;
import com.citelens.paper.domain.ExternalIdType;
import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.paper.domain.VenueClassifier;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class OpenAlexBatchAdapter implements AcademicBatchSourcePort {
    private static final Logger log = LoggerFactory.getLogger(OpenAlexBatchAdapter.class);
    private static final long LIST_FILTER_COST_MICRO_USD = 100L;
    private static final Pattern REPO_URL_PATTERN =
            Pattern.compile("https?://(?:github\\.com|huggingface\\.co)/[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+");

    private final RestClient restClient;
    private final CiteLensRuntimeProperties properties;
    private final DailyBudgetTracker budgetTracker;
    private final VenueClassifier venueClassifier;
    private final CitationAccelerationCalculator accelerationCalculator;

    public OpenAlexBatchAdapter(
            RestClient academicRestClient,
            CiteLensRuntimeProperties properties,
            DailyBudgetTracker budgetTracker,
            VenueClassifier venueClassifier,
            CitationAccelerationCalculator accelerationCalculator
    ) {
        this.restClient = academicRestClient;
        this.properties = properties;
        this.budgetTracker = budgetTracker;
        this.venueClassifier = venueClassifier;
        this.accelerationCalculator = accelerationCalculator;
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
        String joined = String.join("|", openAlexIds);
        return executeWorksFilter("openalex_id:" + joined);
    }

    private List<NormalizedPaperDraft> executeWorksFilter(String filterExpr) {
        if (budgetTracker.consume(LIST_FILTER_COST_MICRO_USD)) {
            log.warn("OpenAlex daily budget crossed WARN threshold ({} micro-USD)", budgetTracker.currentSpentMicroUsd());
        }
        var cfg = properties.academic().openalex();
        try {
            JsonNode root = restClient.get()
                    .uri(cfg.baseUrl() + "/works?filter={filter}&per-page=50&mailto={mailto}&api_key={key}",
                            filterExpr, cfg.mailto(), cfg.apiKey())
                    .retrieve()
                    .body(JsonNode.class);
            if (root == null || !root.path("results").isArray()) {
                return List.of();
            }
            List<NormalizedPaperDraft> drafts = new ArrayList<>();
            for (JsonNode work : root.path("results")) {
                NormalizedPaperDraft draft = mapWork(work);
                if (draft != null) {
                    drafts.add(draft);
                }
            }
            return drafts;
        } catch (RestClientException ex) {
            throw new DomainException(ErrorCode.EXTERNAL_SOURCE_ERROR, "OpenAlex batch request failed", ex);
        }
    }

    private NormalizedPaperDraft mapWork(JsonNode work) {
        String title = work.path("title").asText("").trim();
        if (title.isEmpty()) {
            return null;
        }
        Map<ExternalIdType, String> extIds = new EnumMap<>(ExternalIdType.class);
        Integer arxivVersion = extractIds(work, extIds);
        if (extIds.isEmpty()) {
            return null;
        }
        String abstractText = reconstructAbstract(work.path("abstract_inverted_index"));
        LocalDate pubDate = parseDate(work.path("publication_date").asText(null));
        Integer pubYear = work.hasNonNull("publication_year") ? work.get("publication_year").asInt() : null;
        String venueRaw = work.path("primary_location").path("source").path("display_name").asText(null);
        String repoUrl = findRepoUrl(abstractText);
        boolean isOa = work.path("open_access").path("is_oa").asBoolean(false);
        String oaPdfUrl = isOa ? work.path("open_access").path("oa_url").asText(null) : null;
        String oaLicense = isOa ? work.path("primary_location").path("license").asText(null) : null;
        int citations = work.path("cited_by_count").asInt(0);
        BigDecimal accel = computeAcceleration(work.path("counts_by_year"));
        List<String> refs = extractReferencedIds(work.path("referenced_works"));

        return new NormalizedPaperDraft(
                title, abstractText, pubDate, pubYear, arxivVersion,
                venueRaw, venueClassifier.classify(venueRaw), List.of(),
                repoUrl != null, repoUrl, isOa, oaPdfUrl, oaLicense,
                citations, 0, accel, extIds, refs
        );
    }

    private Integer extractIds(JsonNode work, Map<ExternalIdType, String> extIds) {
        String oaRaw = work.path("id").asText("");
        if (!oaRaw.isBlank()) {
            int slash = oaRaw.lastIndexOf('/');
            extIds.put(ExternalIdType.OPENALEX, slash >= 0 ? oaRaw.substring(slash + 1) : oaRaw);
        }
        Integer arxivVersion = null;
        String doiRaw = work.path("doi").asText("");
        if (!doiRaw.isBlank()) {
            Doi doi = new Doi(doiRaw);
            if (doi.isArxivDoi()) {
                ArxivId ax = ArxivId.parse(doi.extractArxivId().orElseThrow());
                extIds.put(ExternalIdType.ARXIV, ax.baseId());
                arxivVersion = ax.version();
            } else {
                extIds.put(ExternalIdType.DOI, doi.value());
            }
        }
        return arxivVersion;
    }

    private BigDecimal computeAcceleration(JsonNode countsByYear) {
        if (!countsByYear.isArray() || countsByYear.isEmpty()) {
            return BigDecimal.ZERO;
        }
        int recent = countsByYear.get(0).path("cited_by_count").asInt(0);
        int prev = countsByYear.size() > 1 ? countsByYear.get(1).path("cited_by_count").asInt(0) : 0;
        return accelerationCalculator.calculate(recent, 12, prev);
    }

    private List<String> extractReferencedIds(JsonNode refsNode) {
        if (!refsNode.isArray()) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (JsonNode ref : refsNode) {
            String raw = ref.asText("");
            if (!raw.isBlank()) {
                int slash = raw.lastIndexOf('/');
                out.add(slash >= 0 ? raw.substring(slash + 1) : raw);
            }
        }
        return out;
    }

    private String reconstructAbstract(JsonNode inverted) {
        if (!inverted.isObject() || inverted.isEmpty()) {
            return null;
        }
        int maxIdx = -1;
        var fields = inverted.fields();
        while (fields.hasNext()) {
            for (JsonNode pos : fields.next().getValue()) {
                maxIdx = Math.max(maxIdx, pos.asInt(-1));
            }
        }
        if (maxIdx < 0 || maxIdx > 2000) {
            return null;
        }
        String[] words = new String[maxIdx + 1];
        var it = inverted.fields();
        while (it.hasNext()) {
            var entry = it.next();
            for (JsonNode pos : entry.getValue()) {
                int idx = pos.asInt(-1);
                if (idx >= 0 && idx < words.length) {
                    words[idx] = entry.getKey();
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (w != null) {
                if (!sb.isEmpty()) {
                    sb.append(' ');
                }
                sb.append(w);
            }
        }
        return sb.toString();
    }

    private String findRepoUrl(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        Matcher m = REPO_URL_PATTERN.matcher(text);
        return m.find() ? m.group() : null;
    }

    private LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw);
        } catch (Exception ignored) {
            return null;
        }
    }
}
