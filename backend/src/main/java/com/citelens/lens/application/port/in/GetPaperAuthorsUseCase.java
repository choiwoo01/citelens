/*
 * @citelens-id: CL-LNS-PIN-005
 * @citelens-feature: lens
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: 단일 논문 소속 저자 목록 및 분석 완료 논문 수 조회 인바운드 포트
 * @citelens-reqs: FR-404
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-PIN-005.md
 * @citelens-depends-on: CL-LNS-DOM-011, CL-SHR-DOM-001
 */
package com.citelens.lens.application.port.in;

import com.citelens.lens.domain.AuthorTrajectory;
import com.citelens.shared.domain.PaperId;
import java.util.List;

public interface GetPaperAuthorsUseCase {
    List<AuthorTrajectory.PaperAuthorItem> execute(PaperId paperId);
}
