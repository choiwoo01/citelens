/*
 * @citelens-id: CL-LNS-PIN-001
 * @citelens-feature: lens
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: 저장된 저자 관점 5축 결과 조회 유스케이스 포트
 * @citelens-reqs: FR-401, FR-402
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-PIN-001.md
 * @citelens-depends-on: CL-LNS-DOM-004, CL-SHR-DOM-001
 */
package com.citelens.lens.application.port.in;

import com.citelens.lens.domain.PaperLens;
import com.citelens.shared.domain.PaperId;
import java.util.Optional;

public interface GetPaperLensUseCase {
    Optional<PaperLens> execute(PaperId paperId, String promptVersionOrNull);
}
