/*
 * @citelens-id: CL-ING-POU-004
 * @citelens-feature: ingestion
 * @citelens-layer: port-out
 * @citelens-pattern: RateLimiterPort
 * @citelens-role: 외부 학술 API 중앙 토큰 버킷 Rate Limiter 포트
 * @citelens-reqs: FR-501, NFR-03
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-POU-004.md
 * @citelens-depends-on: none
 */
package com.citelens.ingestion.application.port.out;

public interface ExternalRateLimiterPort {
    boolean tryAcquire(String sourceKey, int capacity, long refillIntervalMs);

    void acquireBlocking(String sourceKey, int capacity, long refillIntervalMs, long maxWaitMs);
}
