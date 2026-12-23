/*
 * @citelens-id: CL-JOB-AIN-002
 * @citelens-feature: analysisjob
 * @citelens-layer: adapter-in
 * @citelens-pattern: RestController
 * @citelens-role: 비동기 분석 작업 진행 상태 단건 조회 REST 컨트롤러
 * @citelens-reqs: FR-502
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-AIN-002.md
 * @citelens-depends-on: CL-JOB-AIN-001, CL-JOB-PIN-002
 * @citelens-endpoints: GET /api/v1/jobs/{jobId}
 */
package com.citelens.analysisjob.adapter.in.web;

import com.citelens.analysisjob.application.port.in.GetAnalysisJobStatusUseCase;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/jobs")
public class AnalysisJobController {
    private final GetAnalysisJobStatusUseCase getStatusUseCase;

    public AnalysisJobController(GetAnalysisJobStatusUseCase getStatusUseCase) {
        this.getStatusUseCase = getStatusUseCase;
    }

    @GetMapping("/{jobId}")
    public JobStatusResponseDto getJobStatus(@PathVariable UUID jobId) {
        return JobStatusResponseDto.from(getStatusUseCase.getStatus(jobId));
    }
}
