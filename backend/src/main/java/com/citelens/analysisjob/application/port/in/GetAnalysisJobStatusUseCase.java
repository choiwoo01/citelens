/*
 * @citelens-id: CL-JOB-PIN-002
 * @citelens-feature: analysisjob
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: 비동기 분석 작업 상태 단건 조회 인바운드 포트
 * @citelens-reqs: FR-502
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-PIN-002.md
 * @citelens-depends-on: CL-JOB-DOM-003
 */
package com.citelens.analysisjob.application.port.in;

import com.citelens.analysisjob.domain.AnalysisJob;
import java.util.UUID;

public interface GetAnalysisJobStatusUseCase {
    AnalysisJob getStatus(UUID jobId);
}
