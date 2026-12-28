/*
 * @citelens-id: CL-TRE-DOM-011
 * @citelens-feature: dependencytree
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: Co-citation(Prior) 및 Bibliographic Coupling(Derivative) 연관 논문 추천 결과 불변 record
 * @citelens-reqs: FR-304
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-DOM-011.md
 * @citelens-depends-on: CL-PPR-DOM-004, CL-PPR-DOM-014
 */
package com.citelens.dependencytree.domain;

import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.VenueTier;
import java.math.BigDecimal;
import java.util.List;

public record RelatedWorksResult(
        long seedPaperId,
        List<RelatedWorkItem> priorWorks,
        List<RelatedWorkItem> derivativeWorks,
        boolean cacheHit,
        boolean timedOutFallback
) {
    public RelatedWorksResult {
        priorWorks = priorWorks == null ? List.of() : List.copyOf(priorWorks);
        derivativeWorks = derivativeWorks == null ? List.of() : List.copyOf(derivativeWorks);
    }

    public static RelatedWorksResult timedOutFallback(long seedPaperId) {
        return new RelatedWorksResult(seedPaperId, List.of(), List.of(), false, true);
    }

    public RelatedWorksResult withCacheHit(boolean hit) {
        return new RelatedWorksResult(seedPaperId, priorWorks, derivativeWorks, hit, timedOutFallback);
    }

    public record RelatedWorkItem(
            long paperId,
            String title,
            int publishedYear,
            VenueTier venueTier,
            ReviewStatus reviewStatus,
            int sharedCitationCount,
            int citationCount,
            BigDecimal fwci
    ) {}
}
