/*
 * @citelens-id: CL-TRE-AIN-005
 * @citelens-feature: dependencytree
 * @citelens-layer: adapter-in
 * @citelens-pattern: ResponseDtoRecord
 * @citelens-role: RetractionImpactResponse OpenAPI 1:1 매핑 응답 DTO
 * @citelens-reqs: FR-304
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-AIN-005.md
 * @citelens-depends-on: CL-TRE-DOM-012
 */
package com.citelens.dependencytree.adapter.in.web;

import com.citelens.dependencytree.domain.RetractionImpactReport;
import java.util.List;
import java.util.Map;

public record RetractionImpactResponseDto(
        long seedPaperId,
        String seedTitle,
        String seedReviewStatus,
        String retractionReason,
        String retractionNoticeDoi,
        int maxHops,
        int totalImpactedPapers,
        int criticalMethodOrResultCount,
        boolean truncated,
        Map<Integer, Integer> countsByHop,
        List<ImpactedPaperDto> impactedPapers
) {
    public static RetractionImpactResponseDto from(RetractionImpactReport r) {
        return new RetractionImpactResponseDto(
                r.seedPaperId(),
                r.seedTitle(),
                r.seedReviewStatus().name(),
                r.retractionReason(),
                r.retractionNoticeDoi(),
                r.maxHops(),
                r.totalImpactedPapers(),
                r.criticalMethodOrResultCount(),
                r.truncated(),
                r.countsByHop(),
                r.impactedPapers().stream().map(ImpactedPaperDto::from).toList()
        );
    }

    public record ImpactedPaperDto(
            long paperId,
            String title,
            int publishedYear,
            String venueTier,
            String reviewStatus,
            int hop,
            String intentType,
            String citationStance,
            boolean isInfluential,
            boolean criticalDependency
    ) {
        static ImpactedPaperDto from(RetractionImpactReport.ImpactedPaper p) {
            return new ImpactedPaperDto(
                    p.paperId(), p.title(), p.publishedYear(), p.venueTier().name(),
                    p.reviewStatus().name(), p.hop(), p.intentType(), p.citationStance().name(),
                    p.isInfluential(), p.criticalDependency()
            );
        }
    }
}
