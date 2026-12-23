/*
 * @citelens-id: CL-LNS-POU-002
 * @citelens-feature: lens
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: 관점 추출용 논문 초록 및 본문 후보 메타 스냅샷 조회 포트
 * @citelens-reqs: FR-401, FR-402
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-POU-002.md
 * @citelens-depends-on: CL-LNS-DOM-005, CL-LNS-DOM-009, CL-SHR-DOM-001
 */
package com.citelens.lens.application.port.out;

import com.citelens.lens.domain.FullTextCandidate;
import com.citelens.lens.domain.PaperAbstractSnapshot;
import com.citelens.shared.domain.PaperId;
import java.util.Optional;

public interface LensPaperSourcePort {
    Optional<PaperAbstractSnapshot> findAbstract(PaperId paperId);

    Optional<FullTextCandidate> findFullTextCandidate(PaperId paperId);
}
