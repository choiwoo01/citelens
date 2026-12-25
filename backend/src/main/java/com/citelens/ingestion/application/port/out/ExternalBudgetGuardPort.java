/*
 * @citelens-id: CL-ING-POU-005
 * @citelens-feature: ingestion
 * @citelens-layer: port-out
 * @citelens-pattern: BudgetGuardPort
 * @citelens-role: 외부 학술 API 일일 크레딧 예산(마이크로달러) 분산 원자 차감·하드캡 차단 포트
 * @citelens-reqs: FR-501, NFR-03
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-POU-005.md
 * @citelens-depends-on: none
 */
package com.citelens.ingestion.application.port.out;

public interface ExternalBudgetGuardPort {
    /**
     * Atomically consumes daily budget for the given source key.
     *
     * @return {@code true} only when this call crosses the WARN threshold.
     */
    boolean consume(String sourceKey, long costMicroUsd);

    long currentSpentMicroUsd(String sourceKey);
}
