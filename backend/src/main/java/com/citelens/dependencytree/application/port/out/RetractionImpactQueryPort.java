/*
 * @citelens-id: CL-TRE-POU-005
 * @citelens-feature: dependencytree
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: 철회·우려 논문 하위 1~3홉 폭발 반경(FORWARD CTE) 조회 포트
 * @citelens-reqs: FR-304
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-POU-005.md
 * @citelens-depends-on: CL-SHR-DOM-001, CL-TRE-DOM-012
 */
package com.citelens.dependencytree.application.port.out;

import com.citelens.dependencytree.domain.RetractionImpactReport;
import com.citelens.shared.domain.PaperId;
import java.util.Optional;

public interface RetractionImpactQueryPort {
    Optional<RetractionImpactReport> findImpactReport(PaperId seedPaperId, int maxHops);
}
