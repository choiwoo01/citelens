/*
 * @citelens-id: CL-LNS-PIN-006
 * @citelens-feature: lens
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: 저장된 저자 관점 진화 궤적 조회 인바운드 포트
 * @citelens-reqs: FR-404
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-PIN-006.md
 * @citelens-depends-on: CL-LNS-DOM-011
 */
package com.citelens.lens.application.port.in;

import com.citelens.lens.domain.AuthorTrajectory;
import java.util.Optional;

public interface GetAuthorTrajectoryUseCase {
    Optional<AuthorTrajectory.TrajectoryView> execute(String rawAuthorId, String promptVersionOrNull);
}
