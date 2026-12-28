/*
 * @citelens-id: CL-LNS-POU-007
 * @citelens-feature: lens
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: 저자 프로필·대표 분석 논문(2~6편)·궤적 영속 아웃바운드 포트
 * @citelens-reqs: FR-404
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-POU-007.md
 * @citelens-depends-on: CL-LNS-DOM-004, CL-LNS-DOM-011, CL-SHR-DOM-001
 */
package com.citelens.lens.application.port.out;

import com.citelens.lens.domain.AuthorTrajectory;
import com.citelens.lens.domain.PaperLens;
import com.citelens.shared.domain.PaperId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AuthorTrajectoryRepositoryPort {
    boolean paperExists(PaperId paperId);

    List<AuthorTrajectory.PaperAuthorItem> findAuthorsForPaper(PaperId paperId);

    Optional<AuthorTrajectory.AuthorProfile> findAuthorProfile(String openAlexAuthorId);

    List<AnalyzedAuthorPaper> findRepresentativeAnalyzedPapers(String openAlexAuthorId, int limit);

    Optional<StoredTrajectory> findStoredTrajectory(String openAlexAuthorId, String promptVersionOrNull);

    void saveTrajectory(AuthorTrajectory.TrajectoryView view);

    record AnalyzedAuthorPaper(AuthorTrajectory.RepresentativePaper paper, PaperLens lens) {}

    record StoredTrajectory(
            String openAlexAuthorId,
            String promptVersion,
            int schemaVersion,
            String sourceFingerprint,
            String modelName,
            String overallEvolution,
            List<AuthorTrajectory.RepresentativePaper> papers,
            List<AuthorTrajectory.TrajectoryShift> shifts,
            int omittedShiftCount,
            int promptTokens,
            int completionTokens,
            Instant createdAt
    ) {}
}
