/*
 * @citelens-id: CL-LNS-DOM-009
 * @citelens-feature: lens
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 본문 근거 검증 분석 대상 논문 메타 스냅샷(OA 라이선스·PMCID·분야 포함)
 * @citelens-reqs: FR-402, NFR-07
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-DOM-009.md
 * @citelens-depends-on: CL-PPR-DOM-012, CL-PPR-DOM-014, CL-SHR-DOM-001
 */
package com.citelens.lens.domain;

import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.shared.domain.PaperId;
import java.util.Objects;

public record FullTextCandidate(
        PaperId paperId,
        String title,
        String abstractText,
        ReviewStatus reviewStatus,
        DomainProfile domainProfile,
        boolean isOpenAccess,
        String oaPdfUrl,
        String oaLicense,
        String pmcid
) {
    public FullTextCandidate {
        Objects.requireNonNull(paperId, "paperId must not be null");
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title must not be blank");
        }
        reviewStatus = reviewStatus == null ? ReviewStatus.PREPRINT : reviewStatus;
        domainProfile = domainProfile == null ? DomainProfile.CS_AI : domainProfile;
    }
}
