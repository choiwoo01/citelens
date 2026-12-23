/*
 * @citelens-id: CL-LNS-AIN-002
 * @citelens-feature: lens
 * @citelens-layer: adapter-in
 * @citelens-pattern: ResponseDtoRecord
 * @citelens-role: AnalysisJobResponse OpenAPI 1:1 매핑 응답 DTO
 * @citelens-reqs: FR-502
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AIN-002.md
 * @citelens-depends-on: CL-JOB-DOM-003, CL-LNS-PIN-002
 */
package com.citelens.lens.adapter.in.web;

import com.citelens.analysisjob.domain.AnalysisJob;
import com.citelens.lens.application.port.in.ExtractAbstractLensUseCase;
import java.time.Instant;
import java.util.UUID;

public record AnalysisJobResponseDto(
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
    public static AnalysisJobResponseDto from(ExtractAbstractLensUseCase.JobReceipt r) {
        return new AnalysisJobResponseDto(
                r.jobId(), r.paperId(), r.targetMode(), r.schemaVersion(), r.promptVersion(),
                r.status(), r.retryCount(), r.lastErrorCode(), null, r.createdAt(), r.updatedAt()
        );
    }

    public static AnalysisJobResponseDto from(AnalysisJob j) {
        return new AnalysisJobResponseDto(
                j.jobId(), j.paperId().value(), j.targetMode().name(), j.schemaVersion(),
                j.promptVersion(), j.status().name(), j.retryCount(), j.lastErrorCode(),
                j.lastErrorDetail(), j.createdAt(), j.updatedAt()
        );
    }
}
