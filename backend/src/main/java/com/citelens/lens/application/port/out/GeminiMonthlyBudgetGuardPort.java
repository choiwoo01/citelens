/*
 * @citelens-id: CL-LNS-POU-010
 * @citelens-feature: lens
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: Gemini 월간 LLM 비용 예산(마이크로달러) 분산 원자 차감·하드캡 차단 포트
 * @citelens-reqs: FR-403, FR-404, NFR-03
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-POU-010.md
 * @citelens-depends-on: none
 */
package com.citelens.lens.application.port.out;

public interface GeminiMonthlyBudgetGuardPort {
    void reserveMicroUsd(long costMicroUsd);
}
