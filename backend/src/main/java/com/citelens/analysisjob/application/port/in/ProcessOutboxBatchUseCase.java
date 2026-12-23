/*
 * @citelens-id: CL-JOB-PIN-003
 * @citelens-feature: analysisjob
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: Outbox SKIP LOCKED 배치 소비 및 Lease 만료 회수 인바운드 포트
 * @citelens-reqs: FR-502, NFR-05
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-PIN-003.md
 * @citelens-depends-on: none
 */
package com.citelens.analysisjob.application.port.in;

public interface ProcessOutboxBatchUseCase {
    record BatchSummary(int recoveredLeases, int claimedCount, int succeededCount, int retriedCount, int dlqCount) {}

    BatchSummary processNextBatch(int maxBatchSize);
}
