/*
 * @citelens-id: CL-ING-AOU-004
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: ExplicitMapper
 * @citelens-role: OpenAlex Work JSON 전체 locations 순회·FWCI·Topics·동료심사 신호 매퍼
 * @citelens-reqs: FR-102, NFR-04, NFR-07
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-004.md
 * @citelens-depends-on: CL-ING-AOU-015, CL-PPR-DOM-001, CL-PPR-DOM-002, CL-PPR-DOM-003, CL-PPR-DOM-004, CL-PPR-DOM-005, CL-PPR-DOM-006, CL-PPR-DOM-011, CL-PPR-DOM-012, CL-PPR-DOM-014, CL-PPR-DOM-015, CL-PPR-DOM-016, CL-PPR-DOM-017
 */
package com.citelens.ingestion.adapter.out.external;

import com.citelens.paper.domain.ArxivId;
import com.citelens.paper.domain.CitationAccelerationCalculator;
import com.citelens.paper.domain.Doi;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.ExternalIdType;
import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.paper.domain.PaperIntegrityMetadata;
import com.citelens.paper.domain.PeerReviewStatusClassifier;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.TrustSignals;
import com.citelens.paper.domain.VenueClassifier;
import com.citelens.paper.domain.VenueTier;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class OpenAlexWorkMapper {
    private static final Pattern REPO_URL_PATTERN =
            Pattern.compile("https?://(?:github\\.com|huggingface\\.co)/[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+");
    private final VenueClassifier venueClassifier;
    private final CitationAccelerationCalculator accelerationCalculator;
    private final PeerReviewStatusClassifier statusClassifier;
    private final OpenAlexAuthorExtractor authorExtractor;

    public OpenAlexWorkMapper(
            VenueClassifier vc,
            CitationAccelerationCalculator ac,
            PeerReviewStatusClassifier sc,
            OpenAlexAuthorExtractor authorExtractor
    ) {
        this.venueClassifier = vc;
        this.accelerationCalculator = ac;
        this.statusClassifier = sc;
        this.authorExtractor = authorExtractor;
    }

    public NormalizedPaperDraft mapWork(JsonNode work) {
        String title = work.path("title").asText("").trim();
        Map<ExternalIdType, String> extIds = new EnumMap<>(ExternalIdType.class);
        Integer arxivVersion = extractIds(work, extIds);
        if (title.isEmpty() || extIds.isEmpty()) {
            return null;
        }
        LocationScan loc = scanAllLocations(work);
        VenueTier venueTier = venueClassifier.classify(loc.bestVenue());
        TrustSignals signals = new TrustSignals(
                loc.hasPublished(), loc.hasAccepted(), false, loc.inDoaj(), loc.cwtsCore(),
                venueClassifier.coreRank(loc.bestVenue()), venueClassifier.isWorkshop(loc.bestVenue()),
                loc.bestSourceType(), work.path("type").asText(null),
                work.path("is_retracted").asBoolean(false) || work.path("is_pulled").asBoolean(false), null
        );
        PeerReviewStatusClassifier.Classification cls = statusClassifier.classify(venueTier, signals);
        if (cls.reviewStatus() == ReviewStatus.EXCLUDED_NOISE) {
            return null;
        }
        String abstractText = reconstructAbstract(work.path("abstract_inverted_index"));
        String repoUrl = findRepoUrl(abstractText);
        boolean isOa = work.path("open_access").path("is_oa").asBoolean(false);
        return new NormalizedPaperDraft(
                title, abstractText, parseDate(work.path("publication_date").asText(null)),
                work.hasNonNull("publication_year") ? work.get("publication_year").asInt() : null,
                arxivVersion, loc.bestVenue(), venueTier, List.of(), repoUrl != null, repoUrl, isOa,
                isOa ? work.path("open_access").path("oa_url").asText(null) : null,
                isOa ? work.path("primary_location").path("license").asText(null) : null,
                work.path("cited_by_count").asInt(0), 0, computeAcceleration(work.path("counts_by_year")),
                extIds, extractReferencedIds(work.path("referenced_works")), buildIntegrity(work, cls, signals),
                authorExtractor.extract(work.path("authorships"))
        );
    }

    private LocationScan scanAllLocations(JsonNode work) {
        String bestVenue = work.path("primary_location").path("source").path("display_name").asText(null);
        String bestType = work.path("primary_location").path("source").path("type").asText(null);
        boolean pub = false, acc = false, doaj = false, core = false;
        List<JsonNode> candidates = new ArrayList<>();
        if (work.path("primary_location").isObject()) {
            candidates.add(work.path("primary_location"));
        }
        if (work.path("locations").isArray()) {
            work.path("locations").forEach(candidates::add);
        }
        for (JsonNode loc : candidates) {
            String ver = loc.path("version").asText("");
            String srcType = loc.path("source").path("type").asText("");
            String venue = loc.path("source").path("display_name").asText("");
            pub |= loc.path("is_published").asBoolean(false) || "publishedVersion".equals(ver);
            acc |= loc.path("is_accepted").asBoolean(false) || "acceptedVersion".equals(ver);
            doaj |= loc.path("source").path("is_in_doaj").asBoolean(false);
            core |= loc.path("source").path("is_core").asBoolean(false);
            boolean peerVenue = "journal".equalsIgnoreCase(srcType) || "conference".equalsIgnoreCase(srcType);
            if (peerVenue && !venue.isBlank() && !"journal".equalsIgnoreCase(bestType)
                    && !"conference".equalsIgnoreCase(bestType)) {
                bestVenue = venue;
                bestType = srcType;
            }
        }
        return new LocationScan(bestVenue, bestType, pub, acc, doaj, core);
    }

    private PaperIntegrityMetadata buildIntegrity(
            JsonNode work, PeerReviewStatusClassifier.Classification cls, TrustSignals signals
    ) {
        JsonNode pt = work.path("primary_topic");
        String domain = pt.path("domain").path("display_name").asText(null);
        String field = pt.path("field").path("display_name").asText(null);
        String subfield = pt.path("subfield").path("display_name").asText(null);
        Set<String> topics = new LinkedHashSet<>();
        addIfPresent(topics, pt.path("display_name").asText(""));
        if (work.path("topics").isArray()) {
            for (JsonNode t : work.path("topics")) {
                if (topics.size() < 6) {
                    addIfPresent(topics, t.path("display_name").asText(""));
                }
            }
        }
        BigDecimal fwci = work.hasNonNull("fwci") ? BigDecimal.valueOf(work.get("fwci").asDouble()) : null;
        JsonNode pctNode = work.path("cited_by_percentile_year").path("max");
        Integer pct = pctNode.isNumber() ? pctNode.asInt() : null;
        return new PaperIntegrityMetadata(
                DomainProfile.fromOpenAlexDomainField(domain, field), field, subfield,
                new ArrayList<>(topics), cls.documentType(), cls.reviewStatus(), null, null, fwci, pct, signals
        );
    }

    private Integer extractIds(JsonNode work, Map<ExternalIdType, String> extIds) {
        String oaRaw = work.path("id").asText("");
        if (!oaRaw.isBlank()) {
            extIds.put(ExternalIdType.OPENALEX, oaRaw.substring(oaRaw.lastIndexOf('/') + 1));
        }
        String doiRaw = work.path("doi").asText("");
        if (doiRaw.isBlank()) {
            return null;
        }
        Doi doi = new Doi(doiRaw);
        if (doi.isArxivDoi()) {
            ArxivId ax = ArxivId.parse(doi.extractArxivId().orElseThrow());
            extIds.put(ExternalIdType.ARXIV, ax.baseId());
            return ax.version();
        }
        extIds.put(ExternalIdType.DOI, doi.value());
        return null;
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
                out.add(raw.substring(raw.lastIndexOf('/') + 1));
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
            var e = it.next();
            for (JsonNode pos : e.getValue()) {
                int idx = pos.asInt(-1);
                if (idx >= 0 && idx < words.length) {
                    words[idx] = e.getKey();
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (w != null) {
                sb.append(sb.isEmpty() ? "" : " ").append(w);
            }
        }
        return sb.toString();
    }

    private void addIfPresent(Set<String> target, String value) {
        if (value != null && !value.isBlank()) {
            target.add(value);
        }
    }

    private String findRepoUrl(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        Matcher m = REPO_URL_PATTERN.matcher(text);
        return m.find() ? m.group() : null;
    }

    private LocalDate parseDate(String raw) {
        try {
            return (raw == null || raw.isBlank()) ? null : LocalDate.parse(raw);
        } catch (Exception ignored) {
            return null;
        }
    }

    private record LocationScan(
            String bestVenue, String bestSourceType, boolean hasPublished,
            boolean hasAccepted, boolean inDoaj, boolean cwtsCore
    ) {}
}
