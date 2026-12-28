/*
 * @citelens-id: CL-TRE-DOM-008
 * @citelens-feature: dependencytree
 * @citelens-layer: domain
 * @citelens-pattern: DomainInvariant
 * @citelens-role: S2 인용 문맥 스니펫 저장 상한(간선당 2개, 각 500자, 합계 1,000자, JSONB 직렬화 1,180자) 불변식 절삭기
 * @citelens-reqs: FR-303, NFR-07
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-DOM-008.md
 * @citelens-depends-on: none
 */
package com.citelens.dependencytree.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class CitationContextSnippet {
    public static final int MAX_SNIPPETS = 2;
    public static final int MAX_SNIPPET_CHARS = 500;
    public static final int MAX_TOTAL_CHARS = 1_000;
    public static final int MAX_SERIALIZED_JSON_CHARS = 1_180;
    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]");

    private CitationContextSnippet() {}

    public static List<String> truncateSnippets(List<String> raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        List<String> out = new ArrayList<>(MAX_SNIPPETS);
        int remainingRaw = MAX_TOTAL_CHARS;
        int remainingJson = MAX_SERIALIZED_JSON_CHARS - 2; // outer []
        for (String item : raw) {
            if (out.size() >= MAX_SNIPPETS || remainingRaw <= 0) {
                break;
            }
            if (item == null) {
                continue;
            }
            String cleaned = CONTROL_CHARS.matcher(item).replaceAll("").replaceAll("\\s+", " ").trim();
            if (cleaned.isEmpty()) {
                continue;
            }
            int sepCost = out.isEmpty() ? 0 : 2; // ", " in PostgreSQL jsonb::text
            int elementJsonBudget = remainingJson - sepCost - 2; // surrounding quotes
            if (elementJsonBudget <= 0) {
                break;
            }
            int rawLimit = Math.min(MAX_SNIPPET_CHARS, remainingRaw);
            cleaned = trimToBudgets(cleaned, rawLimit, elementJsonBudget);
            if (!cleaned.isEmpty()) {
                out.add(cleaned);
                remainingRaw -= cleaned.length();
                remainingJson -= sepCost + 2 + escapedJsonChars(cleaned);
            }
        }
        return List.copyOf(out);
    }

    public static int estimateJsonbTextLength(List<String> snippets) {
        if (snippets == null || snippets.isEmpty()) {
            return 2;
        }
        int total = 2; // []
        for (int i = 0; i < snippets.size(); i++) {
            if (i > 0) {
                total += 2; // ", "
            }
            total += 2 + escapedJsonChars(snippets.get(i));
        }
        return total;
    }

    private static String trimToBudgets(String cleaned, int rawLimit, int jsonBudget) {
        String candidate = safeSubstring(cleaned, rawLimit).trim();
        while (!candidate.isEmpty() && escapedJsonChars(candidate) > jsonBudget) {
            int nextLen = Math.min(candidate.length() - 1, Math.max(0, jsonBudget));
            candidate = safeSubstring(candidate, nextLen).trim();
        }
        return candidate;
    }

    private static String safeSubstring(String text, int maxChars) {
        if (maxChars <= 0) {
            return "";
        }
        if (text.length() <= maxChars) {
            return text;
        }
        int end = maxChars;
        if (Character.isHighSurrogate(text.charAt(end - 1))) {
            end--;
        }
        return end <= 0 ? "" : text.substring(0, end);
    }

    private static int escapedJsonChars(String text) {
        int len = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"' || c == '\\') {
                len += 2;
            } else {
                len += 1;
            }
        }
        return len;
    }
}
