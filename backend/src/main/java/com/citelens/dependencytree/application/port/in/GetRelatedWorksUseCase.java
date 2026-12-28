/*
 * @citelens-id: CL-TRE-PIN-002
 * @citelens-feature: dependencytree
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: Co-citation 및 Bibliographic Coupling 연관 논문 조회 유스케이스 포트
 * @citelens-reqs: FR-304
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-PIN-002.md
 * @citelens-depends-on: CL-SHR-DOM-001, CL-TRE-DOM-011
 */
package com.citelens.dependencytree.application.port.in;

import com.citelens.dependencytree.domain.RelatedWorksResult;
import com.citelens.shared.domain.PaperId;

public interface GetRelatedWorksUseCase {
    RelatedWorksResult execute(PaperId seedPaperId, int limit);
}
