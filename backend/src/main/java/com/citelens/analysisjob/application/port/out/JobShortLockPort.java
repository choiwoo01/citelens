/*
 * @citelens-id: CL-JOB-POU-002
 * @citelens-feature: analysisjob
 * @citelens-layer: port-out
 * @citelens-pattern: LockPort
 * @citelens-role: 중복 분석 등록 완화용 짧은 Redis 선점 락(Short-Lock) 포트
 * @citelens-reqs: FR-502, NFR-03
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-POU-002.md
 * @citelens-depends-on: none
 */
package com.citelens.analysisjob.application.port.out;

import java.time.Duration;
import java.util.Optional;

public interface JobShortLockPort {
    Optional<String> tryAcquire(String lockKey, Duration ttl);

    boolean release(String lockKey, String ownerToken);
}
