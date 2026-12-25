/*
 * @citelens-id: CL-JOB-APP-001
 * @citelens-feature: analysisjob
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: 동료심사 검증·Short-Lock·DB Unique·Transactional Outbox 원자 등록 핸들러
 * @citelens-reqs: FR-502, NFR-03
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-APP-001.md
 * @citelens-depends-on: CL-JOB-DOM-001, CL-JOB-DOM-002, CL-JOB-DOM-003, CL-JOB-PIN-001, CL-JOB-POU-001, CL-JOB-POU-002, CL-PPR-DOM-014, CL-SHR-CFG-003, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.analysisjob.application.service;

import com.citelens.analysisjob.application.port.in.EnqueueLensAnalysisJobUseCase;
import com.citelens.analysisjob.application.port.out.AnalysisJobRepositoryPort;
import com.citelens.analysisjob.application.port.out.JobShortLockPort;
import com.citelens.analysisjob.domain.AnalysisJob;
import com.citelens.analysisjob.domain.JobStatus;
import com.citelens.analysisjob.domain.TargetMode;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class EnqueueLensAnalysisJobHandler implements EnqueueLensAnalysisJobUseCase {
    private static final Duration SHORT_LOCK_TTL = Duration.ofSeconds(5);

    private final AnalysisJobRepositoryPort repositoryPort;
    private final JobShortLockPort shortLockPort;
    private final CiteLensRuntimeProperties properties;
    private final Clock clock;

    public EnqueueLensAnalysisJobHandler(
            AnalysisJobRepositoryPort repositoryPort,
            JobShortLockPort shortLockPort,
            CiteLensRuntimeProperties properties,
            Clock clock
    ) {
        this.repositoryPort = repositoryPort;
        this.shortLockPort = shortLockPort;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public EnqueueResult enqueue(Command command) {
        ReviewStatus status = repositoryPort.findPaperReviewStatus(command.paperId())
                .orElseThrow(() -> new DomainException(
                        ErrorCode.PAPER_NOT_FOUND, "Paper not found for paperId=" + command.paperId().value()
                ));
        if (!status.isAllowedForLensExtraction()) {
            throw new DomainException(
                    ErrorCode.INVALID_REQUEST,
                    "Lens analysis is restricted to peer-reviewed papers (current status: " + status.name() + ")"
            );
        }

        TargetMode mode = command.targetMode() == null ? TargetMode.FULL_TEXT : command.targetMode();
        int schemaVer = properties.prompt().lensSchemaVersion();
        String promptVer = properties.prompt().lensPromptVersion();
        String lockKey = "citelens:job:enq:" + command.paperId().value()
                + ":" + mode.name() + ":" + schemaVer + ":" + promptVer;

        Optional<String> lockToken = shortLockPort.tryAcquire(lockKey, SHORT_LOCK_TTL);
        try {
            AnalysisJobRepositoryPort.EnqueueRecord rec = repositoryPort.enqueueJobAndOutboxAtomic(
                    UUID.randomUUID(), command.paperId(), mode, schemaVer, promptVer, clock.instant()
            );
            AnalysisJob job = rec.job();
            boolean done = job.status() == JobStatus.DONE || job.status() == JobStatus.PARTIAL;
            return new EnqueueResult(job, done);
        } finally {
            lockToken.ifPresent(token -> shortLockPort.release(lockKey, token));
        }
    }
}
