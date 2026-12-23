/*
 * @citelens-id: CL-PPR-DOM-005
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: DomainPolicy
 * @citelens-role: 학회·저널 별칭 사전 기반 VenueTier, ICORE 랭크, 워크숍 판별 정책
 * @citelens-reqs: FR-101, FR-102
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-005.md
 * @citelens-depends-on: CL-PPR-DOM-004
 */
package com.citelens.paper.domain;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class VenueClassifier {
    private final Map<String, VenueTier> aliasMap;
    private final List<String> preprintKeywords;
    private final Map<String, String> coreRankMap;
    private final List<String> workshopKeywords;

    public VenueClassifier(Map<String, VenueTier> aliasMap, List<String> preprintKeywords) {
        this(aliasMap, preprintKeywords, Map.of(), List.of("workshop", "findings", "companion", "demo", "poster"));
    }

    public VenueClassifier(
            Map<String, VenueTier> aliasMap,
            List<String> preprintKeywords,
            Map<String, String> coreRankMap,
            List<String> workshopKeywords
    ) {
        this.aliasMap = Map.copyOf(Objects.requireNonNull(aliasMap, "aliasMap must not be null"));
        this.preprintKeywords = List.copyOf(Objects.requireNonNull(preprintKeywords, "preprintKeywords must not be null"));
        this.coreRankMap = Map.copyOf(Objects.requireNonNull(coreRankMap, "coreRankMap must not be null"));
        this.workshopKeywords = List.copyOf(Objects.requireNonNull(workshopKeywords, "workshopKeywords must not be null"));
    }

    public VenueTier classify(String rawVenue) {
        if (rawVenue == null || rawVenue.isBlank()) {
            return VenueTier.PREPRINT_ONLY;
        }
        String normalized = rawVenue.trim().toLowerCase(Locale.ROOT);
        VenueTier exact = aliasMap.get(normalized);
        if (exact != null) {
            return exact;
        }
        for (Map.Entry<String, VenueTier> entry : aliasMap.entrySet()) {
            if (entry.getKey().length() >= 4 && normalized.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        for (String keyword : preprintKeywords) {
            if (normalized.contains(keyword.toLowerCase(Locale.ROOT))) {
                return VenueTier.PREPRINT_ONLY;
            }
        }
        return VenueTier.OTHER_VENUE;
    }

    public String coreRank(String rawVenue) {
        if (rawVenue == null || rawVenue.isBlank() || isWorkshop(rawVenue)) {
            return null;
        }
        String normalized = rawVenue.trim().toLowerCase(Locale.ROOT);
        String exact = coreRankMap.get(normalized);
        if (exact != null) {
            return exact;
        }
        for (Map.Entry<String, String> entry : coreRankMap.entrySet()) {
            if (entry.getKey().length() >= 4 && normalized.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    public boolean isWorkshop(String rawVenue) {
        if (rawVenue == null || rawVenue.isBlank()) {
            return false;
        }
        String normalized = rawVenue.trim().toLowerCase(Locale.ROOT);
        for (String kw : workshopKeywords) {
            if (normalized.contains(kw.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
