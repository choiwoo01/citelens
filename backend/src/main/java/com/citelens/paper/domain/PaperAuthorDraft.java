/*
 * @citelens-id: CL-PPR-DOM-021
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: OpenAlex 저자 메타데이터 및 논문 내 저자 순번 정규화 불변 값 객체
 * @citelens-reqs: FR-103, FR-404
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-021.md
 * @citelens-depends-on: none
 */
package com.citelens.paper.domain;

public record PaperAuthorDraft(
        String openAlexAuthorId,
        String displayName,
        String orcid,
        int position,
        boolean corresponding
) {
    public PaperAuthorDraft {
        if (openAlexAuthorId == null || openAlexAuthorId.isBlank()) {
            throw new IllegalArgumentException("openAlexAuthorId must not be blank");
        }
        if (displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("displayName must not be blank");
        }
        if (position < 1) {
            throw new IllegalArgumentException("author position must be >= 1");
        }
        openAlexAuthorId = openAlexAuthorId.trim();
        displayName = safeSubstring(displayName.trim(), 300).trim();
        orcid = (orcid == null || orcid.isBlank()) ? null : safeSubstring(orcid.trim(), 64);
    }

    private static String safeSubstring(String text, int maxChars) {
        if (text.length() <= maxChars) {
            return text;
        }
        int end = maxChars;
        if (Character.isHighSurrogate(text.charAt(end - 1))) {
            end--;
        }
        return end <= 0 ? "" : text.substring(0, end);
    }
}
