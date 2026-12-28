/*
 * @citelens-id: CL-LNS-APP-007
 * @citelens-feature: lens
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: 저자 대표 동료심사 분석 논문(2~6편) 기반 관점 진화 궤적 생성·검증·영속 핸들러
 * @citelens-reqs: FR-404, NFR-04, NFR-05
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-APP-007.md
 * @citelens-depends-on: CL-LNS-DOM-004, CL-LNS-DOM-011, CL-LNS-DOM-012, CL-LNS-PIN-007, CL-LNS-POU-007, CL-LNS-POU-008, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.lens.application.service;

import com.citelens.lens.application.port.in.GenerateAuthorTrajectoryUseCase;
import com.citelens.lens.application.port.out.AuthorTrajectoryLlmPort;
import com.citelens.lens.application.port.out.AuthorTrajectoryRepositoryPort;
import com.citelens.lens.domain.AuthorTrajectory;
import com.citelens.lens.domain.AuthorTrajectoryVerifier;
import com.citelens.lens.domain.PaperLens;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class GenerateAuthorTrajectoryHandler implements GenerateAuthorTrajectoryUseCase {
    private final AuthorTrajectoryRepositoryPort repositoryPort;
    private final AuthorTrajectoryLlmPort llmPort;

    public GenerateAuthorTrajectoryHandler(
            AuthorTrajectoryRepositoryPort repositoryPort, AuthorTrajectoryLlmPort llmPort
    ) {
        this.repositoryPort = repositoryPort;
        this.llmPort = llmPort;
    }

    @Override
    public AuthorTrajectory.TrajectoryView execute(String rawAuthorId, boolean forceRefresh) {
        String authorId = AuthorTrajectory.normalizeAuthorId(rawAuthorId);
        AuthorTrajectory.AuthorProfile profile = repositoryPort.findAuthorProfile(authorId)
                .orElseThrow(() -> new DomainException(
                        ErrorCode.AUTHOR_NOT_FOUND, "Author not found for authorId=" + authorId
                ));
        List<AuthorTrajectoryRepositoryPort.AnalyzedAuthorPaper> papers =
                repositoryPort.findRepresentativeAnalyzedPapers(authorId, AuthorTrajectory.MAX_PAPERS);
        if (papers.size() < AuthorTrajectory.MIN_PAPERS) {
            throw new DomainException(
                    ErrorCode.UNPROCESSABLE_ENTITY,
                    "Author trajectory requires at least 2 analyzed peer-reviewed papers"
            );
        }
        String fingerprint = AuthorTrajectory.computeSourceFingerprint(
                llmPort.promptVersion(),
                papers.stream().map(AuthorTrajectoryRepositoryPort.AnalyzedAuthorPaper::paper).toList()
        );
        if (!forceRefresh) {
            Optional<AuthorTrajectoryRepositoryPort.StoredTrajectory> storedOpt =
                    repositoryPort.findStoredTrajectory(authorId, llmPort.promptVersion());
            if (storedOpt.isPresent() && fingerprint.equals(storedOpt.get().sourceFingerprint())) {
                var s = storedOpt.get();
                return new AuthorTrajectory.TrajectoryView(
                        profile, s.promptVersion(), s.schemaVersion(), s.sourceFingerprint(),
                        false, s.modelName(), s.overallEvolution(), s.papers(), s.shifts(),
                        s.omittedShiftCount(), s.promptTokens(), s.completionTokens(), s.createdAt()
                );
            }
        }
        // Intentionally outside @Transactional so external Gemini invocation holds no DB connection.
        AuthorTrajectory.TrajectoryView raw = llmPort.generate(profile, papers, fingerprint);
        Map<Long, PaperLens> lensesByPaper = new LinkedHashMap<>();
        for (var p : papers) {
            lensesByPaper.put(p.paper().paperId(), p.lens());
        }
        AuthorTrajectory.TrajectoryView verified = AuthorTrajectoryVerifier.verify(raw, lensesByPaper);
        repositoryPort.saveTrajectory(verified);
        return verified;
    }
}
