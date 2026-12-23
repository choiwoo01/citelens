/*
 * @citelens-id: CL-JOB-AIN-001
 * @citelens-feature: analysisjob
 * @citelens-layer: adapter-in
 * @citelens-pattern: ResponseDtoRecord
 * @citelens-role: AnalysisJobResponse OpenAPI 1:1 매핑 응답 DTO
 * @citelens-reqs: FR-502
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-AIN-001.md
 * @citelens-depends-on: CL-JOB-DOM-003
 */
package com.citelens.analysisjob.adapter.in.web;

import com.citelens.analysisjob.domain.AnalysisJob;
import java.time.Instant;
import java.util.UUID;

public record JobStatusResponseDto(
        UUID jobId,
        long paperId,
        String targetMode,
        int schemaVersion,
        String promptVersion,
        String status,
        int retryCount,
        String lastErrorCode,
        String lastErrorDetail,
        Instant createdAt,
        Instant updatedAt
) {
    public static JobStatusResponseDto from(AnalysisJob job) {
        return new JobStatusResponseDto(
                job.jobId(),
                job.paperId().value(),
                job.targetMode().name(),
                job.schemaVersion(),
                job.promptVersion(),
                job.status().name(),
                job.retryCount(),
                job.lastErrorCode(),
                job.lastErrorDetail(),
                job.createdAt(),
                job.updatedAt()
        );
    }
}
