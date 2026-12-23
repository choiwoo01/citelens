/*
 * @citelens-id: CL-TRE-DOM-003
 * @citelens-feature: dependencytree
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: DB 재귀 CTE 후보 노드 메타데이터(동료심사 상태·FWCI 포함) 불변 record
 * @citelens-reqs: FR-301, FR-302
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-DOM-003.md
 * @citelens-depends-on: CL-PPR-DOM-004, CL-PPR-DOM-013, CL-PPR-DOM-014
 */
package com.citelens.dependencytree.domain;

import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.VenueTier;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CandidateNode(
        long paperId,
        String title,
        LocalDate publishedDate,
        int publishedYear,
        VenueTier venueTier,
        ReviewStatus reviewStatus,
        DocumentType documentType,
        BigDecimal fwci,
        boolean hasCode,
        int influentialCitations,
        int depth
) {}
