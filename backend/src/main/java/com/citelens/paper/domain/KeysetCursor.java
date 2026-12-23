/*
 * @citelens-id: CL-PPR-DOM-008
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: Base64 URL-safe Keyset 커서 인코딩·디코딩 불변 값 객체
 * @citelens-reqs: FR-101, NFR-01
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-008.md
 * @citelens-depends-on: none
 */
package com.citelens.paper.domain;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public record KeysetCursor(String sortValue, long paperId) {
    private static final String DELIMITER = "|";

    public KeysetCursor {
        if (sortValue == null || sortValue.isBlank()) {
            throw new IllegalArgumentException("Cursor sortValue must not be blank");
        }
        if (paperId <= 0L) {
            throw new IllegalArgumentException("Cursor paperId must be positive");
        }
    }

    public String encode() {
        String raw = sortValue + DELIMITER + paperId;
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    public static KeysetCursor decode(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Cursor token must not be blank");
        }
        try {
            String decoded = new String(
                    Base64.getUrlDecoder().decode(token.trim()),
                    StandardCharsets.UTF_8
            );
            int sep = decoded.lastIndexOf(DELIMITER);
            if (sep <= 0 || sep >= decoded.length() - 1) {
                throw new IllegalArgumentException("Malformed cursor format");
            }
            String sortVal = decoded.substring(0, sep);
            long id = Long.parseLong(decoded.substring(sep + 1));
            return new KeysetCursor(sortVal, id);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid Keyset cursor token", ex);
        }
    }
}
