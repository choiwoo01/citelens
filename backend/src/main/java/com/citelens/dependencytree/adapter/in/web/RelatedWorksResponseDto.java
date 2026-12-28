/*
 * @citelens-id: CL-TRE-AIN-003
 * @citelens-feature: dependencytree
 * @citelens-layer: adapter-in
 * @citelens-pattern: ResponseDtoRecord
 * @citelens-role: RelatedWorksResponse OpenAPI 1:1 매핑 응답 DTO
 * @citelens-reqs: FR-304
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-AIN-003.md
 * @citelens-depends-on: CL-TRE-DOM-011
 */
package com.citelens.dependencytree.adapter.in.web;

import com.citelens.dependencytree.domain.RelatedWorksResult;
import java.math.BigDecimal;
import java.util.List;

public record RelatedWorksResponseDto(
        long seedPaperId,
        boolean cacheHit,
        boolean timedOutFallback,
        List<RelatedWorkItemDto> priorWorks,
        List<RelatedWorkItemDto> derivativeWorks
) {
    public static RelatedWorksResponseDto from(RelatedWorksResult r) {
        return new RelatedWorksResponseDto(
                r.seedPaperId(),
                r.cacheHit(),
                r.timedOutFallback(),
                r.priorWorks().stream().map(RelatedWorkItemDto::from).toList(),
                r.derivativeWorks().stream().map(RelatedWorkItemDto::from).toList()
        );
    }

    public record RelatedWorkItemDto(
            long paperId,
            String title,
            int publishedYear,
            String venueTier,
            String reviewStatus,
            int sharedCitationCount,
            int citationCount,
            BigDecimal fwci
    ) {
        static RelatedWorkItemDto from(RelatedWorksResult.RelatedWorkItem item) {
            return new RelatedWorkItemDto(
                    item.paperId(), item.title(), item.publishedYear(),
                    item.venueTier().name(), item.reviewStatus().name(),
                    item.sharedCitationCount(), item.citationCount(), item.fwci()
            );
        }
    }
}
