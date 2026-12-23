/*
 * @citelens-id: CL-JOB-APP-002
 * @citelens-feature: analysisjob
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: 비동기 분석 작업 상태 단건 조회 핸들러
 * @citelens-reqs: FR-502
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-APP-002.md
 * @citelens-depends-on: CL-JOB-DOM-003, CL-JOB-PIN-002, CL-JOB-POU-001, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.analysisjob.application.service;

import com.citelens.analysisjob.application.port.in.GetAnalysisJobStatusUseCase;
import com.citelens.analysisjob.application.port.out.AnalysisJobRepositoryPort;
import com.citelens.analysisjob.domain.AnalysisJob;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class GetAnalysisJobStatusHandler implements GetAnalysisJobStatusUseCase {
    private final AnalysisJobRepositoryPort repositoryPort;

    public GetAnalysisJobStatusHandler(AnalysisJobRepositoryPort repositoryPort) {
        this.repositoryPort = repositoryPort;
    }

    @Override
    public AnalysisJob getStatus(UUID jobId) {
        return repositoryPort.findById(jobId)
                .orElseThrow(() -> new DomainException(ErrorCode.JOB_NOT_FOUND, "Analysis job not found: " + jobId));
    }
}
