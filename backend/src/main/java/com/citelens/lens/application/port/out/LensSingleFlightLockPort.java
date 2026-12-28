/*
 * @citelens-id: CL-LNS-POU-009
 * @citelens-feature: lens
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: Diff Lens·저자 궤적 캐시 스탬피드 방지용 UUID 토큰 기반 분산 Single-Flight 락 포트
 * @citelens-reqs: FR-403, FR-404, NFR-03
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-POU-009.md
 * @citelens-depends-on: none
 */
package com.citelens.lens.application.port.out;

import java.time.Duration;
import java.util.Optional;

public interface LensSingleFlightLockPort {
    Optional<String> tryAcquire(String lockKey, Duration ttl);

    void release(String lockKey, String ownerToken);
}
