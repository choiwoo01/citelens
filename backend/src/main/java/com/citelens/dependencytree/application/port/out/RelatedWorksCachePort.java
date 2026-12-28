/*
 * @citelens-id: CL-TRE-POU-004
 * @citelens-feature: dependencytree
 * @citelens-layer: port-out
 * @citelens-pattern: CachePort
 * @citelens-role: 연관 논문 추천 결과 Redis 캐시(30분 TTL) 포트
 * @citelens-reqs: FR-304, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-POU-004.md
 * @citelens-depends-on: CL-TRE-DOM-011
 */
package com.citelens.dependencytree.application.port.out;

import com.citelens.dependencytree.domain.RelatedWorksResult;
import java.util.Optional;

public interface RelatedWorksCachePort {
    Optional<RelatedWorksResult> get(long seedPaperId, int limit);

    void put(long seedPaperId, int limit, RelatedWorksResult result);
}
