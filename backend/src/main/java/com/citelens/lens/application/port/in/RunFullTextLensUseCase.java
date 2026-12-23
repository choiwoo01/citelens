/*
 * @citelens-id: CL-LNS-PIN-003
 * @citelens-feature: lens
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: 본문 파싱·원문 근거 검증(>=0.90)·1회 축 재시도 기반 저자 관점 실행 포트
 * @citelens-reqs: FR-401, FR-402, NFR-04
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-PIN-003.md
 * @citelens-depends-on: CL-LNS-DOM-004, CL-SHR-DOM-001
 */
package com.citelens.lens.application.port.in;

import com.citelens.lens.domain.PaperLens;
import com.citelens.shared.domain.PaperId;

public interface RunFullTextLensUseCase {
    record Command(PaperId paperId, int schemaVersion, String promptVersion) {}

    record ExecutionOutcome(PaperLens lens, boolean partial) {}

    ExecutionOutcome run(Command command);
}
