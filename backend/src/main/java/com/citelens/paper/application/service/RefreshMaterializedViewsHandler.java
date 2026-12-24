/*
 * @citelens-id: CL-PPR-APP-003
 * @citelens-feature: paper
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: Materialized View 무중단 동시 리프레시 유스케이스 핸들러(락 경합 시 409)
 * @citelens-reqs: FR-101, NFR-08
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-APP-003.md
 * @citelens-depends-on: CL-PPR-PIN-003, CL-PPR-POU-004, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.paper.application.service;

import com.citelens.paper.application.port.in.RefreshMaterializedViewsUseCase;
import com.citelens.paper.application.port.out.MaterializedViewRefreshPort;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import java.time.Clock;
import org.springframework.stereotype.Service;

@Service
public class RefreshMaterializedViewsHandler implements RefreshMaterializedViewsUseCase {
    private final MaterializedViewRefreshPort refreshPort;
    private final Clock clock;

    public RefreshMaterializedViewsHandler(MaterializedViewRefreshPort refreshPort, Clock clock) {
        this.refreshPort = refreshPort;
        this.clock = clock;
    }

    @Override
    public Result refreshAll() {
        long startMs = clock.millis();
        var counts = refreshPort.tryRefreshAllConcurrently()
                .orElseThrow(() -> new DomainException(
                        ErrorCode.CONFLICT,
                        "Materialized view refresh is already running"
                ));
        long elapsedMs = Math.max(0L, clock.millis() - startMs);
        return new Result(counts.refreshedViews(), counts.facetRows(), counts.hubRows(), elapsedMs);
    }
}
