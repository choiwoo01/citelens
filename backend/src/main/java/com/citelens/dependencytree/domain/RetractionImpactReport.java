/*
 * @citelens-id: CL-TRE-DOM-012
 * @citelens-feature: dependencytree
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 철회·우려 논문의 하위 1~3홉 인용 영향 반경(Blast Radius) 분석 리포트 불변 record
 * @citelens-reqs: FR-304
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-DOM-012.md
 * @citelens-depends-on: CL-PPR-DOM-004, CL-PPR-DOM-014, CL-TRE-DOM-007
 */
package com.citelens.dependencytree.domain;

import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.VenueTier;
import java.util.List;
import java.util.Map;

public record RetractionImpactReport(
        long seedPaperId,
        String seedTitle,
        ReviewStatus seedReviewStatus,
        String retractionReason,
        String retractionNoticeDoi,
        int maxHops,
        int totalImpactedPapers,
        int criticalMethodOrResultCount,
        boolean truncated,
        Map<Integer, Integer> countsByHop,
        List<ImpactedPaper> impactedPapers
) {
    public RetractionImpactReport {
        countsByHop = countsByHop == null ? Map.of() : Map.copyOf(countsByHop);
        impactedPapers = impactedPapers == null ? List.of() : List.copyOf(impactedPapers);
    }

    public record ImpactedPaper(
            long paperId,
            String title,
            int publishedYear,
            VenueTier venueTier,
            ReviewStatus reviewStatus,
            int hop,
            String intentType,
            CitationStance citationStance,
            boolean isInfluential,
            boolean criticalDependency
    ) {
        public ImpactedPaper {
            citationStance = citationStance == null ? CitationStance.UNCLASSIFIED : citationStance;
        }
    }
}
