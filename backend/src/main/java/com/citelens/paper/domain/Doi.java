/*
 * @citelens-id: CL-PPR-DOM-001
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: DOI 정규화 및 10.48550/arxiv.* 프리프린트 강등 식별 값 객체
 * @citelens-reqs: FR-102
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-001.md
 * @citelens-depends-on: none
 */
package com.citelens.paper.domain;

import java.util.Locale;
import java.util.Optional;

public record Doi(String value) {
    private static final String ARXIV_DOI_PREFIX = "10.48550/arxiv.";

    public Doi {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("DOI must not be blank");
        }
        String cleaned = value.trim();
        if (cleaned.regionMatches(true, 0, "https://doi.org/", 0, 16)) {
            cleaned = cleaned.substring(16);
        } else if (cleaned.regionMatches(true, 0, "http://doi.org/", 0, 15)) {
            cleaned = cleaned.substring(15);
        } else if (cleaned.regionMatches(true, 0, "http://dx.doi.org/", 0, 18)) {
            cleaned = cleaned.substring(18);
        } else if (cleaned.regionMatches(true, 0, "https://dx.doi.org/", 0, 19)) {
            cleaned = cleaned.substring(19);
        } else if (cleaned.regionMatches(true, 0, "doi:", 0, 4)) {
            cleaned = cleaned.substring(4);
        }
        value = cleaned.trim().toLowerCase(Locale.ROOT);
        if (value.isEmpty() || !value.startsWith("10.")
                || value.indexOf('|') >= 0 || value.indexOf(',') >= 0 || value.indexOf(';') >= 0
                || value.chars().anyMatch(c -> c <= 0x20 || c == 0x7F || c == '\\')) {
            throw new IllegalArgumentException("Invalid DOI format: " + cleaned);
        }
    }

    public boolean isArxivDoi() {
        return value.startsWith(ARXIV_DOI_PREFIX);
    }

    public Optional<String> extractArxivId() {
        if (!isArxivDoi()) {
            return Optional.empty();
        }
        String extracted = value.substring(ARXIV_DOI_PREFIX.length()).trim();
        return extracted.isEmpty() ? Optional.empty() : Optional.of(extracted);
    }
}
