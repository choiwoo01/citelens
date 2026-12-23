/*
 * @citelens-id: CL-LNS-DOM-005
 * @citelens-feature: lens
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 초록 기반 관점 추출용 논문 입력 스냅샷 record (동료심사 상태 포함)
 * @citelens-reqs: FR-401, NFR-04
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-DOM-005.md
 * @citelens-depends-on: CL-PPR-DOM-014, CL-SHR-DOM-001
 */
package com.citelens.lens.domain;

import com.citelens.paper.domain.ReviewStatus;
import com.citelens.shared.domain.PaperId;
import java.util.Objects;

public record PaperAbstractSnapshot(
        PaperId paperId,
        String title,
        String abstractText,
        ReviewStatus reviewStatus
) {
    public PaperAbstractSnapshot {
        Objects.requireNonNull(paperId, "paperId must not be null");
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Paper title must not be blank");
        }
        if (abstractText == null || abstractText.isBlank()) {
            throw new IllegalArgumentException("Paper abstractText must not be blank");
        }
        reviewStatus = reviewStatus == null ? ReviewStatus.PREPRINT : reviewStatus;
    }
}
