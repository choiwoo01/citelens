/*
 * @citelens-id: CL-PPR-AIN-001
 * @citelens-feature: paper
 * @citelens-layer: adapter-in
 * @citelens-pattern: ResponseDtoRecord
 * @citelens-role: 논문 검색 응답 OpenAPI 1:1 매핑 DTO(searchMode 포함) 및 명시적 Mapper
 * @citelens-reqs: FR-101
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-AIN-001.md
 * @citelens-depends-on: CL-PPR-DOM-010, CL-PPR-DOM-020
 */
package com.citelens.paper.adapter.in.web;

import com.citelens.paper.domain.PaperSearchMode;
import com.citelens.paper.domain.PaperSummaryView;
import java.math.BigDecimal;
import java.util.List;

public record PaperSearchResponseDto(
        List<PaperItemDto> items,
        String nextCursor,
        boolean hasNext,
        String searchMode
) {
    public static PaperSearchResponseDto from(
            List<PaperSummaryView> views, String nextCursor, boolean hasNext, PaperSearchMode searchMode
    ) {
        return new PaperSearchResponseDto(
                views.stream().map(PaperItemDto::from).toList(),
                nextCursor,
                hasNext,
                searchMode == null ? PaperSearchMode.LEXICAL.name() : searchMode.name()
        );
    }

    public record PaperItemDto(
            long paperId,
            String title,
            int publishedYear,
            String venueRaw,
            String venueTier,
            String domainProfile,
            String documentType,
            String reviewStatus,
            BigDecimal fwci,
            Integer citedByPercentile,
            List<String> topics,
            String retractionReason,
            List<String> categories,
            boolean hasCode,
            String primaryRepoUrl,
            boolean isOpenAccess,
            int citationCount,
            int influentialCitations,
            BigDecimal citationAcceleration
    ) {
        static PaperItemDto from(PaperSummaryView v) {
            return new PaperItemDto(
                    v.paperId().value(),
                    v.title(),
                    v.publishedYear(),
                    v.venueRaw(),
                    v.venueTier().name(),
                    v.domainProfile().name(),
                    v.documentType().name(),
                    v.reviewStatus().name(),
                    v.fwci(),
                    v.citedByPercentile(),
                    v.topics(),
                    v.retractionReason(),
                    v.categories(),
                    v.hasCode(),
                    v.primaryRepoUrl(),
                    v.isOpenAccess(),
                    v.citationCount(),
                    v.influentialCitations(),
                    v.citationAcceleration()
            );
        }
    }
}
