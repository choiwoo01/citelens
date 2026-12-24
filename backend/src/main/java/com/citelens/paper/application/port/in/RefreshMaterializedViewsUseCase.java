/*
 * @citelens-id: CL-PPR-PIN-003
 * @citelens-feature: paper
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: 패싯·인용 허브 Materialized View 동시 리프레시 유스케이스 인바운드 포트
 * @citelens-reqs: FR-101, NFR-08
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-PIN-003.md
 * @citelens-depends-on: none
 */
package com.citelens.paper.application.port.in;

import java.util.List;

public interface RefreshMaterializedViewsUseCase {
    Result refreshAll();

    record Result(
            List<String> refreshedViews,
            long facetRows,
            long hubRows,
            long elapsedMillis
    ) {}
}
