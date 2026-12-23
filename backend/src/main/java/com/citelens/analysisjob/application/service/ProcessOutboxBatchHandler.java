/*
 * @citelens-id: CL-JOB-APP-003
 * @citelens-feature: analysisjob
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: Lease 회수·SKIP LOCKED 소비·트랜잭션 외 본문 분석 실행·Fencing 확정 핸들러
 * @citelens-reqs: FR-502, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-APP-003.md
 * @citelens-depends-on: CL-JOB-DOM-001, CL-JOB-DOM-003, CL-JOB-DOM-004, CL-JOB-PIN-003, CL-JOB-POU-001, CL-LNS-PIN-003, CL-SHR-CFG-003, CL-SHR-DOM-003
 */
package com.citelens.analysisjob.application.service;

import com.citelens.analysisjob.application.port.in.ProcessOutboxBatchUseCase;
import com.citelens.analysisjob.application.port.out.AnalysisJobRepositoryPort;
import com.citelens.analysisjob.domain.AnalysisJob;
import com.citelens.analysisjob.domain.JobStatus;
import com.citelens.analysisjob.domain.OutboxEvent;
import com.citelens.lens.application.port.in.RunFullTextLensUseCase;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ProcessOutboxBatchHandler implements ProcessOutboxBatchUseCase {
    private static final Logger log = LoggerFactory.getLogger(ProcessOutboxBatchHandler.class);

    private final AnalysisJobRepositoryPort repositoryPort;
    private final RunFullTextLensUseCase runFullTextLensUseCase;
    private final CiteLensRuntimeProperties properties;
    private final Clock clock;

    public ProcessOutboxBatchHandler(
            AnalysisJobRepositoryPort repositoryPort,
            RunFullTextLensUseCase runFullTextLensUseCase,
            CiteLensRuntimeProperties properties,
            Clock clock
    ) {
        this.repositoryPort = repositoryPort;
        this.runFullTextLensUseCase = runFullTextLensUseCase;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public BatchSummary processNextBatch(int maxBatchSize) {
        int limit = Math.max(1, Math.min(50, maxBatchSize));
        Instant now = clock.instant();
        int recovered = repositoryPort.recoverExpiredLeases(now);
        List<OutboxEvent> events = repositoryPort.claimReadyOutboxEvents(limit, now);
        int succeeded = 0;
        int retried = 0;
        int dlq = 0;
        int leaseSeconds = Math.max(15, properties.jobs().leaseSeconds());
        int maxRetries = Math.max(1, properties.jobs().maxRetries());

        for (OutboxEvent event : events) {
            UUID jobId = parseJobId(event.aggregateId());
            if (jobId == null) {
                continue;
            }
            Instant start = clock.instant();
            Optional<AnalysisJob> leased = repositoryPort.acquireLease(jobId, start, start.plusSeconds(leaseSeconds));
            if (leased.isEmpty()) {
                continue;
            }
            AnalysisJob job = leased.get();
            try {
                // Intentionally outside @Transactional so DB connections are released during parser/LLM calls.
                var outcome = runFullTextLensUseCase.run(new RunFullTextLensUseCase.Command(
                        job.paperId(), job.schemaVersion(), job.promptVersion()
                ));
                JobStatus finalStatus = outcome.partial() ? JobStatus.PARTIAL : JobStatus.DONE;
                if (repositoryPort.completeJobWithFencing(job.jobId(), finalStatus, clock.instant())) {
                    succeeded++;
                }
            } catch (RuntimeException ex) {
                String errCode = ex instanceof DomainException de ? de.errorCode().code() : "PROCESSING_ERROR";
                var transition = job.computeFailureTransition(maxRetries, errCode, ex.getMessage(), clock.instant());
                repositoryPort.failOrDlqJobWithFencing(
                        job.jobId(), transition.nextStatus(), transition.nextRetryCount(),
                        transition.nextRetryAt(), transition.errorCode(), transition.errorDetail(), clock.instant()
                );
                if (transition.nextStatus() == JobStatus.DLQ) {
                    dlq++;
                } else {
                    retried++;
                }
                log.warn("Analysis job {} transitioned to {} (retry={}, err={} {}): {}",
                        job.jobId(), transition.nextStatus(), transition.nextRetryCount(),
                        errCode, ex.getClass().getSimpleName(), transition.errorDetail());
            }
        }
        return new BatchSummary(recovered, events.size(), succeeded, retried, dlq);
    }

    private UUID parseJobId(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
