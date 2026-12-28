/*
 * @citelens-id: CL-LNS-APP-007
 * @citelens-feature: lens
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: 저자 대표 분석 논문(2~6편) 기반 관점 진화 궤적 Single-Flight 생성·지문 캐시·검증 핸들러
 * @citelens-reqs: FR-404, NFR-04, NFR-05
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-APP-007.md
 * @citelens-depends-on: CL-LNS-DOM-004, CL-LNS-DOM-011, CL-LNS-DOM-012, CL-LNS-PIN-007, CL-LNS-POU-007, CL-LNS-POU-008, CL-LNS-POU-009, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.lens.application.service;

import com.citelens.lens.application.port.in.GenerateAuthorTrajectoryUseCase;
import com.citelens.lens.application.port.out.AuthorTrajectoryLlmPort;
import com.citelens.lens.application.port.out.AuthorTrajectoryRepositoryPort;
import com.citelens.lens.application.port.out.LensSingleFlightLockPort;
import com.citelens.lens.domain.AuthorTrajectory;
import com.citelens.lens.domain.AuthorTrajectoryVerifier;
import com.citelens.lens.domain.PaperLens;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class GenerateAuthorTrajectoryHandler implements GenerateAuthorTrajectoryUseCase {
    private static final Duration LOCK_TTL = Duration.ofSeconds(30);
    private final AuthorTrajectoryRepositoryPort repositoryPort;
    private final AuthorTrajectoryLlmPort llmPort;
    private final LensSingleFlightLockPort singleFlightLock;

    public GenerateAuthorTrajectoryHandler(
            AuthorTrajectoryRepositoryPort repositoryPort,
            AuthorTrajectoryLlmPort llmPort,
            LensSingleFlightLockPort singleFlightLock
    ) {
        this.repositoryPort = repositoryPort;
        this.llmPort = llmPort;
        this.singleFlightLock = singleFlightLock;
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
        Map<Long, PaperLens> lensesByPaper = new LinkedHashMap<>();
        for (var p : papers) {
            lensesByPaper.put(p.paper().paperId(), p.lens());
        }
        String fingerprint = AuthorTrajectory.computeSourceFingerprint(
                llmPort.promptVersion(), llmPort.schemaVersion(),
                papers.stream().map(AuthorTrajectoryRepositoryPort.AnalyzedAuthorPaper::paper).toList(),
                lensesByPaper
        );
        if (!forceRefresh) {
            Optional<AuthorTrajectory.TrajectoryView> cached = findFreshCache(authorId, profile, fingerprint);
            if (cached.isPresent()) {
                return cached.get();
            }
        }
        String lockKey = "citelens:lock:traj:" + authorId;
        var lockResult = singleFlightLock.tryAcquire(lockKey, LOCK_TTL);
        if (lockResult instanceof LensSingleFlightLockPort.LockResult.Busy) {
            return awaitWinnerTrajectory(authorId, profile, fingerprint);
        }
        String token = lockResult instanceof LensSingleFlightLockPort.LockResult.Acquired acq ? acq.token() : null;
        try {
            if (!forceRefresh) {
                Optional<AuthorTrajectory.TrajectoryView> cached = findFreshCache(authorId, profile, fingerprint);
                if (cached.isPresent()) {
                    return cached.get();
                }
            }
            // Intentionally outside @Transactional so external Gemini invocation holds no DB connection.
            AuthorTrajectory.TrajectoryView raw = llmPort.generate(profile, papers, fingerprint);
            AuthorTrajectory.TrajectoryView verified = AuthorTrajectoryVerifier.verify(raw, lensesByPaper);
            repositoryPort.saveTrajectory(verified);
            return verified;
        } finally {
            if (token != null) {
                singleFlightLock.release(lockKey, token);
            }
        }
    }

    private AuthorTrajectory.TrajectoryView awaitWinnerTrajectory(
            String authorId, AuthorTrajectory.AuthorProfile profile, String fingerprint
    ) {
        for (int i = 0; i < 20; i++) {
            try {
                Thread.sleep(100L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            }
            Optional<AuthorTrajectory.TrajectoryView> found = findFreshCache(authorId, profile, fingerprint);
            if (found.isPresent()) {
                return found.get();
            }
        }
        throw new DomainException(ErrorCode.CONFLICT, "Author trajectory generation already in progress; retry shortly");
    }

    private Optional<AuthorTrajectory.TrajectoryView> findFreshCache(
            String authorId, AuthorTrajectory.AuthorProfile profile, String fingerprint
    ) {
        return repositoryPort.findStoredTrajectory(authorId, llmPort.promptVersion())
                .filter(s -> s.schemaVersion() == llmPort.schemaVersion() && fingerprint.equals(s.sourceFingerprint()))
                .map(s -> new AuthorTrajectory.TrajectoryView(
                        profile, s.promptVersion(), s.schemaVersion(), s.sourceFingerprint(),
                        false, s.modelName(), s.overallEvolution(), s.papers(), s.shifts(),
                        s.omittedShiftCount(), s.promptTokens(), s.completionTokens(), s.createdAt()
                ));
    }
}
