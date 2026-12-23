/*
 * @citelens-id: CL-PPR-DOM-009
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 논문 고급 필터·분야 프로파일·동료심사 신뢰 조건 불변 record
 * @citelens-reqs: FR-101
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-009.md
 * @citelens-depends-on: CL-PPR-DOM-004, CL-PPR-DOM-007, CL-PPR-DOM-008, CL-PPR-DOM-012, CL-PPR-DOM-013
 */
package com.citelens.paper.domain;

import java.math.BigDecimal;
import java.util.List;

public record PaperFilterCriteria(
        String query,
        List<String> categories,
        List<VenueTier> venueTiers,
        Integer yearFrom,
        Integer yearTo,
        Boolean hasCode,
        Integer minCitations,
        DomainProfile domainProfile,
        boolean peerReviewedOnly,
        boolean excludeRetracted,
        List<DocumentType> documentTypes,
        BigDecimal minFwci,
        List<String> topics,
        PaperSortBy sortBy,
        KeysetCursor cursor,
        int limit,
        boolean hybrid
) {
    public PaperFilterCriteria {
        categories = categories == null ? List.of() : List.copyOf(categories);
        venueTiers = venueTiers == null ? List.of() : List.copyOf(venueTiers);
        documentTypes = documentTypes == null ? List.of() : List.copyOf(documentTypes);
        topics = topics == null ? List.of() : List.copyOf(topics);
        sortBy = sortBy == null ? PaperSortBy.CITATION_ACCELERATION : sortBy;
        if (query != null && query.length() > 200) {
            throw new IllegalArgumentException("Query length must be <= 200");
        }
        if (yearFrom != null && (yearFrom < 1900 || yearFrom > 2100)) {
            throw new IllegalArgumentException("yearFrom out of range: " + yearFrom);
        }
        if (yearTo != null && (yearTo < 1900 || yearTo > 2100)) {
            throw new IllegalArgumentException("yearTo out of range: " + yearTo);
        }
        if (yearFrom != null && yearTo != null && yearFrom > yearTo) {
            throw new IllegalArgumentException("yearFrom must be <= yearTo");
        }
        if (minCitations != null && minCitations < 0) {
            throw new IllegalArgumentException("minCitations must be >= 0");
        }
        if (minFwci != null && minFwci.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("minFwci must be >= 0");
        }
        if (limit < 1 || limit > 50) {
            throw new IllegalArgumentException("limit must be between 1 and 50, got: " + limit);
        }
    }

    public PaperFilterCriteria(
            String query, List<String> categories, List<VenueTier> venueTiers,
            Integer yearFrom, Integer yearTo, Boolean hasCode, Integer minCitations,
            DomainProfile domainProfile, boolean peerReviewedOnly, boolean excludeRetracted,
            List<DocumentType> documentTypes, BigDecimal minFwci, List<String> topics,
            PaperSortBy sortBy, KeysetCursor cursor, int limit
    ) {
        this(query, categories, venueTiers, yearFrom, yearTo, hasCode, minCitations,
                domainProfile, peerReviewedOnly, excludeRetracted, documentTypes, minFwci, topics,
                sortBy, cursor, limit, false);
    }

    public PaperFilterCriteria(
            String query, List<String> categories, List<VenueTier> venueTiers,
            Integer yearFrom, Integer yearTo, Boolean hasCode, Integer minCitations,
            PaperSortBy sortBy, KeysetCursor cursor, int limit
    ) {
        this(query, categories, venueTiers, yearFrom, yearTo, hasCode, minCitations,
                null, true, true, List.of(), null, List.of(), sortBy, cursor, limit, false);
    }

    public PaperFilterCriteria withoutCursor() {
        return new PaperFilterCriteria(
                query, categories, venueTiers, yearFrom, yearTo, hasCode, minCitations,
                domainProfile, peerReviewedOnly, excludeRetracted, documentTypes, minFwci, topics,
                sortBy, null, limit, hybrid
        );
    }
}
