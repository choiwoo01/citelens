/*
 * @citelens-id: CL-TRE-DOM-008
 * @citelens-feature: dependencytree
 * @citelens-layer: domain
 * @citelens-pattern: DomainInvariant
 * @citelens-role: S2 인용 문맥 스니펫 저장 상한(간선당 최대 2개, 각 500자, 합계 1,000자) 불변식 절삭기
 * @citelens-reqs: FR-303, NFR-07
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-DOM-008.md
 * @citelens-depends-on: none
 */
package com.citelens.dependencytree.domain;

import java.util.ArrayList;
import java.util.List;

public final class CitationContextSnippet {
    public static final int MAX_SNIPPETS = 2;
    public static final int MAX_SNIPPET_CHARS = 500;
    public static final int MAX_TOTAL_CHARS = 1_000;

    private CitationContextSnippet() {}

    public static List<String> truncateSnippets(List<String> raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        List<String> out = new ArrayList<>(MAX_SNIPPETS);
        int remaining = MAX_TOTAL_CHARS;
        for (String item : raw) {
            if (out.size() >= MAX_SNIPPETS || remaining <= 0) {
                break;
            }
            if (item == null) {
                continue;
            }
            String cleaned = item.replaceAll("\\s+", " ").trim();
            if (cleaned.isEmpty()) {
                continue;
            }
            int limit = Math.min(MAX_SNIPPET_CHARS, remaining);
            if (cleaned.length() > limit) {
                cleaned = cleaned.substring(0, limit).trim();
            }
            if (!cleaned.isEmpty()) {
                out.add(cleaned);
                remaining -= cleaned.length();
            }
        }
        return List.copyOf(out);
    }
}
