/*
 * @citelens-id: CL-JOB-POU-001
 * @citelens-feature: analysisjob
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: analysis_jobs 및 outbox_events 원자 등록·Lease·Fencing 영속 포트
 * @citelens-reqs: FR-502, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-POU-001.md
 * @citelens-depends-on: CL-JOB-DOM-001, CL-JOB-DOM-002, CL-JOB-DOM-003, CL-JOB-DOM-004, CL-PPR-DOM-014, CL-SHR-DOM-001
 */
package com.citelens.analysisjob.application.port.out;

import com.citelens.analysisjob.domain.AnalysisJob;
import com.citelens.analysisjob.domain.JobStatus;
import com.citelens.analysisjob.domain.OutboxEvent;
import com.citelens.analysisjob.domain.TargetMode;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.shared.domain.PaperId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AnalysisJobRepositoryPort {
    record EnqueueRecord(AnalysisJob job, boolean createdNew) {}

    Optional<ReviewStatus> findPaperReviewStatus(PaperId paperId);

    Optional<AnalysisJob> findById(UUID jobId);

    EnqueueRecord enqueueJobAndOutboxAtomic(
            UUID jobId, PaperId paperId, TargetMode mode, int schemaVersion, String promptVersion, Instant now
    );

    int recoverExpiredLeases(Instant now);

    List<OutboxEvent> claimReadyOutboxEvents(int limit, Instant now);

    Optional<AnalysisJob> acquireLease(UUID jobId, Instant now, Instant lockedUntil);

    boolean completeJobWithFencing(UUID jobId, JobStatus finalStatus, Instant now);

    boolean failOrDlqJobWithFencing(
            UUID jobId, JobStatus nextStatus, int retryCount, Instant nextRetryAt,
            String errorCode, String errorDetail, Instant now
    );
}
