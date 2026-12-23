/*
 * @citelens-id: CL-JOB-PIN-001
 * @citelens-feature: analysisjob
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: 저자 관점 비동기 분석 작업 멱등 등록(Outbox) 인바운드 포트
 * @citelens-reqs: FR-502, NFR-03
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-PIN-001.md
 * @citelens-depends-on: CL-JOB-DOM-002, CL-JOB-DOM-003, CL-SHR-DOM-001
 */
package com.citelens.analysisjob.application.port.in;

import com.citelens.analysisjob.domain.AnalysisJob;
import com.citelens.analysisjob.domain.TargetMode;
import com.citelens.shared.domain.PaperId;

public interface EnqueueLensAnalysisJobUseCase {
    record Command(PaperId paperId, TargetMode targetMode) {}

    record EnqueueResult(AnalysisJob job, boolean alreadyCompleted) {}

    EnqueueResult enqueue(Command command);
}
