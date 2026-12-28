/*
 * @citelens-id: CL-LNS-APP-004
 * @citelens-feature: lens
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: 0-LLM 5축 비교 매트릭스·422 사전 검증·Single-Flight 종합 캐시·Outbox 큐잉 핸들러
 * @citelens-reqs: FR-403, FR-502, NFR-04
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-APP-004.md
 * @citelens-depends-on: CL-JOB-DOM-002, CL-JOB-PIN-001, CL-LNS-DOM-001, CL-LNS-DOM-004, CL-LNS-DOM-010, CL-LNS-PIN-004, CL-LNS-POU-005, CL-LNS-POU-006, CL-LNS-POU-009, CL-PPR-DOM-014, CL-SHR-DOM-001, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.lens.application.service;

import com.citelens.analysisjob.application.port.in.EnqueueLensAnalysisJobUseCase;
import com.citelens.analysisjob.domain.TargetMode;
import com.citelens.lens.application.port.in.ComparePaperLensesUseCase;
import com.citelens.lens.application.port.out.DiffLensRepositoryPort;
import com.citelens.lens.application.port.out.DiffSynthesisLlmPort;
import com.citelens.lens.application.port.out.LensSingleFlightLockPort;
import com.citelens.lens.domain.DiffLensComparison;
import com.citelens.lens.domain.LensAxisType;
import com.citelens.lens.domain.PaperLens;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.shared.domain.PaperId;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class ComparePaperLensesHandler implements ComparePaperLensesUseCase {
    private static final Duration LOCK_TTL = Duration.ofSeconds(30);
    private final DiffLensRepositoryPort repositoryPort;
    private final DiffSynthesisLlmPort synthesisLlmPort;
    private final EnqueueLensAnalysisJobUseCase enqueueLensUseCase;
    private final LensSingleFlightLockPort singleFlightLock;

    public ComparePaperLensesHandler(
            DiffLensRepositoryPort repositoryPort,
            DiffSynthesisLlmPort synthesisLlmPort,
            EnqueueLensAnalysisJobUseCase enqueueLensUseCase,
            LensSingleFlightLockPort singleFlightLock
    ) {
        this.repositoryPort = repositoryPort;
        this.synthesisLlmPort = synthesisLlmPort;
        this.enqueueLensUseCase = enqueueLensUseCase;
        this.singleFlightLock = singleFlightLock;
    }

    @Override
    public DiffLensComparison.DiffLensResult execute(Command command) {
        List<Long> paperIds = validatePaperIds(command);
        Map<Long, DiffLensRepositoryPort.PaperWithLatestLens> loaded =
                repositoryPort.loadPapersAndLatestLenses(paperIds);
        validateLoadedPapers(paperIds, loaded);

        List<DiffLensComparison.PaperDescriptor> descriptors = new ArrayList<>();
        Map<Long, PaperLens> lensesByPaper = new LinkedHashMap<>();
        List<Long> missingLensIds = new ArrayList<>();
        for (Long id : paperIds) {
            var item = loaded.get(id);
            PaperLens lens = item.latestLens();
            descriptors.add(new DiffLensComparison.PaperDescriptor(
                    item.paperId(), item.title(), item.publishedYear(), item.venueRaw(),
                    item.reviewStatus(), lens != null, lens != null ? lens.sourceMode() : null,
                    lens != null ? lens.createdAt() : null
            ));
            if (lens != null) {
                lensesByPaper.put(id, lens);
            } else {
                missingLensIds.add(id);
            }
        }
        // Validate synthesis eligibility BEFORE enqueueing Outbox jobs so 422 never leaves side effects.
        if (command.includeSynthesis() && lensesByPaper.size() < DiffLensComparison.MIN_PAPERS) {
            throw new DomainException(
                    ErrorCode.UNPROCESSABLE_ENTITY,
                    "Synthesis requires at least 2 analyzed papers with stored lenses"
            );
        }

        List<DiffLensComparison.MatrixRow> matrix = buildMatrix(paperIds, lensesByPaper);
        List<DiffLensComparison.EnqueuedJobRef> enqueued = new ArrayList<>();
        List<Long> skipped = new ArrayList<>();
        if (command.enqueueMissing()) {
            enqueueEligibleMissing(missingLensIds, loaded, enqueued, skipped);
        }

        String comparisonHash = DiffLensComparison.computeComparisonHash(
                paperIds, synthesisLlmPort.promptVersion(), synthesisLlmPort.schemaVersion(), lensesByPaper
        );
        DiffLensComparison.DiffSynthesis synthesis = command.includeSynthesis()
                ? resolveSynthesis(comparisonHash, paperIds, descriptors, lensesByPaper)
                : null;
        return new DiffLensComparison.DiffLensResult(
                comparisonHash, descriptors, matrix, missingLensIds, skipped, enqueued, synthesis
        );
    }

    private List<Long> validatePaperIds(Command command) {
        if (command == null || command.paperIds() == null) {
            throw new DomainException(ErrorCode.INVALID_REQUEST, "paperIds must not be null");
        }
        Set<Long> unique = new LinkedHashSet<>();
        for (Long id : command.paperIds()) {
            if (id == null || id <= 0) {
                throw new DomainException(ErrorCode.INVALID_REQUEST, "Each paperId must be a positive integer");
            }
            unique.add(id);
        }
        if (unique.size() < DiffLensComparison.MIN_PAPERS || unique.size() > DiffLensComparison.MAX_PAPERS) {
            throw new DomainException(ErrorCode.INVALID_REQUEST, "Diff Lens requires between 2 and 5 distinct papers");
        }
        return List.copyOf(unique);
    }

    private void validateLoadedPapers(
            List<Long> paperIds, Map<Long, DiffLensRepositoryPort.PaperWithLatestLens> loaded
    ) {
        for (Long id : paperIds) {
            var entry = loaded.get(id);
            if (entry == null) {
                throw new DomainException(ErrorCode.PAPER_NOT_FOUND, "Paper not found for paperId=" + id);
            }
            if (entry.reviewStatus() == ReviewStatus.RETRACTED
                    || entry.reviewStatus() == ReviewStatus.EXCLUDED_NOISE) {
                throw new DomainException(
                        ErrorCode.UNPROCESSABLE_ENTITY,
                        "Diff Lens blocked for paperId=" + id + " with reviewStatus=" + entry.reviewStatus().name()
                );
            }
        }
    }

    private List<DiffLensComparison.MatrixRow> buildMatrix(List<Long> paperIds, Map<Long, PaperLens> lensesByPaper) {
        List<DiffLensComparison.MatrixRow> rows = new ArrayList<>();
        for (LensAxisType axis : LensAxisType.values()) {
            List<DiffLensComparison.MatrixCell> cells = new ArrayList<>();
            for (Long id : paperIds) {
                PaperLens lens = lensesByPaper.get(id);
                if (lens == null) {
                    cells.add(new DiffLensComparison.MatrixCell(id, false, null, "MISSING", null, null, List.of()));
                    continue;
                }
                PaperLens.AxisContent c = lens.axes().get(axis);
                if (c == null) {
                    cells.add(new DiffLensComparison.MatrixCell(
                            id, true, lens.sourceMode(), "OMITTED_UNVERIFIED", null, null, List.of()
                    ));
                    continue;
                }
                cells.add(new DiffLensComparison.MatrixCell(
                        id, true, lens.sourceMode(), c.status(),
                        firstNonBlank(c.headline(), c.differentiation(), c.gain(), c.boundary()),
                        firstNonBlank(c.detail(), c.priorApproach(), c.costOrConstraint(), c.unsolvedPoint()),
                        c.evidence()
                ));
            }
            rows.add(new DiffLensComparison.MatrixRow(axis, cells));
        }
        return rows;
    }

    private void enqueueEligibleMissing(
            List<Long> missingIds, Map<Long, DiffLensRepositoryPort.PaperWithLatestLens> loaded,
            List<DiffLensComparison.EnqueuedJobRef> enqueued, List<Long> skipped
    ) {
        for (Long id : missingIds) {
            if (!loaded.get(id).reviewStatus().isAllowedForLensExtraction()) {
                skipped.add(id);
                continue;
            }
            var res = enqueueLensUseCase.enqueue(
                    new EnqueueLensAnalysisJobUseCase.Command(new PaperId(id), TargetMode.FULL_TEXT)
            );
            enqueued.add(new DiffLensComparison.EnqueuedJobRef(
                    id, res.job().jobId(), res.job().status().name(), res.alreadyCompleted()
            ));
        }
    }

    private DiffLensComparison.DiffSynthesis resolveSynthesis(
            String comparisonHash, List<Long> paperIds,
            List<DiffLensComparison.PaperDescriptor> descriptors, Map<Long, PaperLens> lensesByPaper
    ) {
        Optional<DiffLensComparison.DiffSynthesis> cached = repositoryPort.findCachedSynthesis(comparisonHash);
        if (cached.isPresent()) {
            return cached.get();
        }
        String lockKey = "citelens:lock:diff:" + comparisonHash;
        var lockResult = singleFlightLock.tryAcquire(lockKey, LOCK_TTL);
        if (lockResult instanceof LensSingleFlightLockPort.LockResult.Busy) {
            return awaitWinnerSynthesis(comparisonHash);
        }
        String token = lockResult instanceof LensSingleFlightLockPort.LockResult.Acquired acq ? acq.token() : null;
        try {
            cached = repositoryPort.findCachedSynthesis(comparisonHash);
            if (cached.isPresent()) {
                return cached.get();
            }
            // Intentionally outside @Transactional so external Gemini synthesis never holds a DB connection.
            DiffLensComparison.DiffSynthesis raw = synthesisLlmPort.synthesize(comparisonHash, descriptors, lensesByPaper);
            DiffLensComparison.DiffSynthesis sanitized = DiffLensComparison.sanitizeSynthesis(raw, lensesByPaper.keySet());
            repositoryPort.saveSynthesis(comparisonHash, paperIds.stream().sorted().toList(), sanitized);
            return repositoryPort.findCachedSynthesis(comparisonHash)
                    .map(w -> new DiffLensComparison.DiffSynthesis(
                            w.comparisonHash(), w.promptVersion(), w.schemaVersion(), w.modelName(),
                            w.executiveSummary(), w.consensus(), w.conflicts(), w.researchGaps(),
                            false, w.promptTokens(), w.completionTokens(), w.createdAt()
                    )).orElse(sanitized);
        } finally {
            if (token != null) {
                singleFlightLock.release(lockKey, token);
            }
        }
    }

    private DiffLensComparison.DiffSynthesis awaitWinnerSynthesis(String comparisonHash) {
        for (int i = 0; i < 20; i++) {
            try {
                Thread.sleep(100L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            }
            Optional<DiffLensComparison.DiffSynthesis> found = repositoryPort.findCachedSynthesis(comparisonHash);
            if (found.isPresent()) {
                return found.get();
            }
        }
        throw new DomainException(ErrorCode.CONFLICT, "Diff Lens synthesis already in progress; retry shortly");
    }

    private String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }
}
