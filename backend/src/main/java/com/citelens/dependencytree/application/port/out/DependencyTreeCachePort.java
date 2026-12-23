/*
 * @citelens-id: CL-TRE-POU-002
 * @citelens-feature: dependencytree
 * @citelens-layer: port-out
 * @citelens-pattern: CachePort
 * @citelens-role: 의존성 트리 서브그래프 Redis 캐시 아웃바운드 포트
 * @citelens-reqs: FR-301, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-POU-002.md
 * @citelens-depends-on: CL-TRE-DOM-004, CL-TRE-DOM-006
 */
package com.citelens.dependencytree.application.port.out;

import com.citelens.dependencytree.domain.DependencyTreeGraph;
import com.citelens.dependencytree.domain.TreeDirection;
import java.util.Optional;

public interface DependencyTreeCachePort {
    Optional<DependencyTreeGraph> get(long seedPaperId, int hops, int maxNodes, TreeDirection direction);

    void put(long seedPaperId, int hops, int maxNodes, TreeDirection direction, DependencyTreeGraph graph);
}
