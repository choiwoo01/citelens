/*
 * @citelens-id: CL-PPR-DOM-010
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: ReadModelRecord
 * @citelens-role: 논문 검색 결과 요약 읽기 모델 불변 record (동료심사·FWCI·Topics 포함)
 * @citelens-reqs: FR-101
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-010.md
 * @citelens-depends-on: CL-PPR-DOM-004, CL-PPR-DOM-012, CL-PPR-DOM-013, CL-PPR-DOM-014, CL-SHR-DOM-001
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
        DomainProfile domainProfile,
        DocumentType documentType,
        ReviewStatus reviewStatus,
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
    public PaperSummaryView {
        domainProfile = domainProfile == null ? DomainProfile.CS_AI : domainProfile;
        documentType = documentType == null ? DocumentType.RESEARCH_ARTICLE : documentType;
        reviewStatus = reviewStatus == null ? ReviewStatus.PREPRINT : reviewStatus;
        topics = topics == null ? List.of() : List.copyOf(topics);
        categories = categories == null ? List.of() : List.copyOf(categories);
        citationAcceleration = citationAcceleration == null ? BigDecimal.ZERO : citationAcceleration;
    }
}
