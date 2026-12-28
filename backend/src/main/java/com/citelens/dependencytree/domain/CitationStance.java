/*
 * @citelens-id: CL-TRE-DOM-007
 * @citelens-feature: dependencytree
 * @citelens-layer: domain
 * @citelens-pattern: ValueEnum
 * @citelens-role: 인용 간선의 지지·반박·언급·미분류 입장(Stance) 열거형
 * @citelens-reqs: FR-303
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-DOM-007.md
 * @citelens-depends-on: none
 */
package com.citelens.dependencytree.domain;

import java.util.Locale;

public enum CitationStance {
    SUPPORTING,
    CONTRASTING,
    MENTIONING,
    UNCLASSIFIED;

    public static CitationStance fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return UNCLASSIFIED;
        }
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return UNCLASSIFIED;
        }
    }
}
