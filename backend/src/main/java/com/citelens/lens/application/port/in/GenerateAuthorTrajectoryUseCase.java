/*
 * @citelens-id: CL-LNS-PIN-007
 * @citelens-feature: lens
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: 저자 관점 진화 궤적 생성·검증·영속 유스케이스 인바운드 포트
 * @citelens-reqs: FR-404
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-PIN-007.md
 * @citelens-depends-on: CL-LNS-DOM-011
 */
package com.citelens.lens.application.port.in;

import com.citelens.lens.domain.AuthorTrajectory;

public interface GenerateAuthorTrajectoryUseCase {
    AuthorTrajectory.TrajectoryView execute(String rawAuthorId, boolean forceRefresh);
}
