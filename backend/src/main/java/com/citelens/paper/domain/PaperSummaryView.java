/*
 * @citelens-id: CL-PPR-DOM-010
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: ReadModelRecord
 * @citelens-role: 논문 검색 결과 요약 읽기 모델 불변 record
 * @citelens-reqs: FR-101
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-010.md
 * @citelens-depends-on: CL-PPR-DOM-004, CL-SHR-DOM-001
 */
package com.citelens.paper.domain;

import com.citelens.shared.domain.PaperId;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PaperSummaryView(
        PaperId paperId,
        String title,
        LocalDate publishedDate,
        int publishedYear,
        String venueRaw,
        VenueTier venueTier,
        List<String> categories,
        boolean hasCode,
        String primaryRepoUrl,
        boolean isOpenAccess,
        int citationCount,
        int influentialCitations,
        BigDecimal citationAcceleration
) {
    public PaperSummaryView {
        categories = categories == null ? List.of() : List.copyOf(categories);
        citationAcceleration = citationAcceleration == null ? BigDecimal.ZERO : citationAcceleration;
    }
}
