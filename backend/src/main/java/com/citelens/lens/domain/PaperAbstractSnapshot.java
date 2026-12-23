/*
 * @citelens-id: CL-LNS-DOM-005
 * @citelens-feature: lens
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 초록 기반 관점 추출용 논문 입력 스냅샷 record
 * @citelens-reqs: FR-401
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-DOM-005.md
 * @citelens-depends-on: CL-SHR-DOM-001
 */
package com.citelens.lens.domain;

import com.citelens.shared.domain.PaperId;
import java.util.Objects;

public record PaperAbstractSnapshot(PaperId paperId, String title, String abstractText) {
    public PaperAbstractSnapshot {
        Objects.requireNonNull(paperId, "paperId must not be null");
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Paper title must not be blank");
        }
        if (abstractText == null || abstractText.isBlank()) {
            throw new IllegalArgumentException("Paper abstractText must not be blank");
        }
    }
}
