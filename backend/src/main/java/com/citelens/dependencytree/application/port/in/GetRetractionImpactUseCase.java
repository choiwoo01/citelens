/*
 * @citelens-id: CL-TRE-PIN-003
 * @citelens-feature: dependencytree
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: 철회·우려 논문 하위 영향 반경 조회 유스케이스 포트
 * @citelens-reqs: FR-304
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-PIN-003.md
 * @citelens-depends-on: CL-SHR-DOM-001, CL-TRE-DOM-012
 */
package com.citelens.dependencytree.application.port.in;

import com.citelens.dependencytree.domain.RetractionImpactReport;
import com.citelens.shared.domain.PaperId;

public interface GetRetractionImpactUseCase {
    RetractionImpactReport execute(PaperId seedPaperId, int maxHops);
}
