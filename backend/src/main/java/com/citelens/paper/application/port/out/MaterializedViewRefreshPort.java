/*
 * @citelens-id: CL-PPR-POU-004
 * @citelens-feature: paper
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: advisory lock 기반 Materialized View CONCURRENTLY 리프레시 아웃바운드 포트
 * @citelens-reqs: FR-101, NFR-08
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-POU-004.md
 * @citelens-depends-on: none
 */
package com.citelens.paper.application.port.out;

import java.util.List;
import java.util.Optional;

public interface MaterializedViewRefreshPort {
    Optional<RefreshCounts> tryRefreshAllConcurrently();

    record RefreshCounts(List<String> refreshedViews, long facetRows, long hubRows) {}
}
