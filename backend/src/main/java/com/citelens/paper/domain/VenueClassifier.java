/*
 * @citelens-id: CL-PPR-DOM-005
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: DomainPolicy
 * @citelens-role: 학회·저널 별칭 사전 기반 VenueTier 분류 정책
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

    public VenueClassifier(Map<String, VenueTier> aliasMap, List<String> preprintKeywords) {
        this.aliasMap = Map.copyOf(Objects.requireNonNull(aliasMap, "aliasMap must not be null"));
        this.preprintKeywords = List.copyOf(Objects.requireNonNull(preprintKeywords, "preprintKeywords must not be null"));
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
}
