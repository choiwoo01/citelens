/*
 * @citelens-id: CL-JOB-DOM-001
 * @citelens-feature: analysisjob
 * @citelens-layer: domain
 * @citelens-pattern: ValueEnum
 * @citelens-role: 비동기 저자 관점 분석 작업 상태 열거형(DLQ 포함)
 * @citelens-reqs: FR-502
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-DOM-001.md
 * @citelens-depends-on: none
 */
package com.citelens.analysisjob.domain;

public enum JobStatus {
    PENDING,
    PROCESSING,
    DONE,
    PARTIAL,
    FAILED,
    DLQ
}
