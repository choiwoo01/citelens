/*
 * @citelens-id: CL-PPR-DOM-002
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: arXiv ID 정규화 및 버전 접미사(vN) 분리 값 객체
 * @citelens-reqs: FR-102
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-002.md
 * @citelens-depends-on: none
 */
package com.citelens.paper.domain;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record ArxivId(String baseId, Integer version) {
    private static final Pattern VERSION_PATTERN = Pattern.compile("^(.+?)v(\\d+)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern LEGACY_PREFIX = Pattern.compile("^[a-z-]+(?:\\.[a-z]{2})?/\\d{7}$", Pattern.CASE_INSENSITIVE);

    public ArxivId {
        if (baseId == null || baseId.isBlank()) {
            throw new IllegalArgumentException("arXiv baseId must not be blank");
        }
        baseId = normalizeLegacyCase(baseId.trim());
        if (version != null && version < 1) {
            throw new IllegalArgumentException("arXiv version must be >= 1, got: " + version);
        }
    }

    public static ArxivId parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("arXiv ID must not be blank");
        }
        String cleaned = stripPrefixOnce(raw.trim());
        Matcher matcher = VERSION_PATTERN.matcher(cleaned);
        if (matcher.matches()) {
            return new ArxivId(matcher.group(1), Integer.parseInt(matcher.group(2)));
        }
        return new ArxivId(cleaned, null);
    }

    private static String normalizeLegacyCase(String value) {
        return LEGACY_PREFIX.matcher(value).matches() ? value.toLowerCase(Locale.ROOT) : value;
    }

    private static String stripPrefixOnce(String input) {
        String s = input;
        if (s.regionMatches(true, 0, "https://arxiv.org/abs/", 0, 22)) {
            s = s.substring(22);
        } else if (s.regionMatches(true, 0, "http://arxiv.org/abs/", 0, 21)) {
            s = s.substring(21);
        } else if (s.regionMatches(true, 0, "arxiv:", 0, 6)) {
            s = s.substring(6);
        }
        return s.trim();
    }
}
