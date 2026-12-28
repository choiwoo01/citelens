/*
 * @citelens-id: CL-TRE-POU-003
 * @citelens-feature: dependencytree
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: Co-citation 및 Bibliographic Coupling 연관 논문 조회 포트
 * @citelens-reqs: FR-304
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-POU-003.md
 * @citelens-depends-on: CL-SHR-DOM-001, CL-TRE-DOM-011
 */
package com.citelens.dependencytree.application.port.out;

import com.citelens.dependencytree.domain.RelatedWorksResult;
import com.citelens.shared.domain.PaperId;
import java.util.Optional;

public interface RelatedWorksQueryPort {
    Optional<RelatedWorksResult> findRelatedWorks(PaperId seedPaperId, int limit);
}
