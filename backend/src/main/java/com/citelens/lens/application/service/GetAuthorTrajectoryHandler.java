/*
 * @citelens-id: CL-LNS-APP-006
 * @citelens-feature: lens
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: 저장된 저자 관점 진화 궤적 조회 및 최신 지문 대비 stale 판정 핸들러
 * @citelens-reqs: FR-404
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-APP-006.md
 * @citelens-depends-on: CL-LNS-DOM-004, CL-LNS-DOM-011, CL-LNS-PIN-006, CL-LNS-POU-007, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.lens.application.service;

import com.citelens.lens.application.port.in.GetAuthorTrajectoryUseCase;
import com.citelens.lens.application.port.out.AuthorTrajectoryRepositoryPort;
import com.citelens.lens.domain.AuthorTrajectory;
import com.citelens.lens.domain.PaperLens;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class GetAuthorTrajectoryHandler implements GetAuthorTrajectoryUseCase {
    private final AuthorTrajectoryRepositoryPort repositoryPort;

    public GetAuthorTrajectoryHandler(AuthorTrajectoryRepositoryPort repositoryPort) {
        this.repositoryPort = repositoryPort;
    }

    @Override
    public Optional<AuthorTrajectory.TrajectoryView> execute(String rawAuthorId, String promptVersionOrNull) {
        String authorId = AuthorTrajectory.normalizeAuthorId(rawAuthorId);
        AuthorTrajectory.AuthorProfile profile = repositoryPort.findAuthorProfile(authorId)
                .orElseThrow(() -> new DomainException(
                        ErrorCode.AUTHOR_NOT_FOUND, "Author not found for authorId=" + authorId
                ));
        Optional<AuthorTrajectoryRepositoryPort.StoredTrajectory> storedOpt =
                repositoryPort.findStoredTrajectory(authorId, promptVersionOrNull);
        if (storedOpt.isEmpty()) {
            return Optional.empty();
        }
        var stored = storedOpt.get();
        List<AuthorTrajectoryRepositoryPort.AnalyzedAuthorPaper> current =
                repositoryPort.findRepresentativeAnalyzedPapers(authorId, AuthorTrajectory.MAX_PAPERS);
        Map<Long, PaperLens> lensesByPaper = new LinkedHashMap<>();
        for (var p : current) {
            lensesByPaper.put(p.paper().paperId(), p.lens());
        }
        String currentFp = AuthorTrajectory.computeSourceFingerprint(
                stored.promptVersion(), stored.schemaVersion(),
                current.stream().map(AuthorTrajectoryRepositoryPort.AnalyzedAuthorPaper::paper).toList(),
                lensesByPaper
        );
        boolean stale = current.size() < AuthorTrajectory.MIN_PAPERS || !stored.sourceFingerprint().equals(currentFp);
        return Optional.of(new AuthorTrajectory.TrajectoryView(
                profile, stored.promptVersion(), stored.schemaVersion(), stored.sourceFingerprint(),
                stale, stored.modelName(), stored.overallEvolution(), stored.papers(),
                stored.shifts(), stored.omittedShiftCount(), stored.promptTokens(),
                stored.completionTokens(), stored.createdAt()
        ));
    }
}
