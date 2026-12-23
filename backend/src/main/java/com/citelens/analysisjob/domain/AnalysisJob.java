/*
 * @citelens-id: CL-JOB-DOM-003
 * @citelens-feature: analysisjob
 * @citelens-layer: domain
 * @citelens-pattern: DomainAggregate
 * @citelens-role: Short-Lock/Lease 분석 작업 상태 머신 및 지수 백오프(10s→30s→90s)·DLQ 전이 모델
 * @citelens-reqs: FR-502, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-DOM-003.md
 * @citelens-depends-on: CL-JOB-DOM-001, CL-JOB-DOM-002, CL-SHR-DOM-001
 */
package com.citelens.analysisjob.domain;

import com.citelens.shared.domain.PaperId;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record AnalysisJob(
        UUID jobId,
        PaperId paperId,
        TargetMode targetMode,
        int schemaVersion,
        String promptVersion,
        JobStatus status,
        int retryCount,
        Instant lockedUntil,
        Instant nextRetryAt,
        String lastErrorCode,
        String lastErrorDetail,
        Instant createdAt,
        Instant updatedAt
) {
    private static final long BASE_BACKOFF_SECONDS = 10L;

    public AnalysisJob {
        Objects.requireNonNull(jobId, "jobId must not be null");
        Objects.requireNonNull(paperId, "paperId must not be null");
        Objects.requireNonNull(targetMode, "targetMode must not be null");
        Objects.requireNonNull(status, "status must not be null");
        if (schemaVersion < 1) {
            throw new IllegalArgumentException("schemaVersion must be >= 1");
        }
        if (promptVersion == null || promptVersion.isBlank()) {
            throw new IllegalArgumentException("promptVersion must not be blank");
        }
        if (retryCount < 0) {
            throw new IllegalArgumentException("retryCount must be >= 0");
        }
    }

    public FailureTransition computeFailureTransition(
            int maxRetries,
            String errorCode,
            String errorDetail,
            Instant now
    ) {
        int nextRetry = retryCount + 1;
        String safeDetail = errorDetail == null ? "" : (errorDetail.length() > 300 ? errorDetail.substring(0, 300) : errorDetail);
        if (nextRetry > maxRetries) {
            return new FailureTransition(JobStatus.DLQ, maxRetries, now, errorCode, safeDetail);
        }
        long delaySeconds = BASE_BACKOFF_SECONDS * (long) Math.pow(3.0, Math.max(0, nextRetry - 1));
        return new FailureTransition(JobStatus.FAILED, nextRetry, now.plusSeconds(delaySeconds), errorCode, safeDetail);
    }

    public record FailureTransition(
            JobStatus nextStatus,
            int nextRetryCount,
            Instant nextRetryAt,
            String errorCode,
            String errorDetail
    ) {}
}
