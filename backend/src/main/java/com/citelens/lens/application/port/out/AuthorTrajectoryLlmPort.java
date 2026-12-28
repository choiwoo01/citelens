/*
 * @citelens-id: CL-LNS-POU-008
 * @citelens-feature: lens
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: 외부 LLM(Gemini) 저자 관점 진화 궤적 추출 아웃바운드 포트
 * @citelens-reqs: FR-404, NFR-05
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-POU-008.md
 * @citelens-depends-on: CL-LNS-DOM-011, CL-LNS-POU-007
 */
package com.citelens.lens.application.port.out;

import com.citelens.lens.domain.AuthorTrajectory;
import java.util.List;

public interface AuthorTrajectoryLlmPort {
    String promptVersion();

    int schemaVersion();

    AuthorTrajectory.TrajectoryView generate(
            AuthorTrajectory.AuthorProfile author,
            List<AuthorTrajectoryRepositoryPort.AnalyzedAuthorPaper> papers,
            String sourceFingerprint
    );
}
