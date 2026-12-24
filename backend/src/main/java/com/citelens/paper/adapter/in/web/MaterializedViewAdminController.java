/*
 * @citelens-id: CL-PPR-AIN-004
 * @citelens-feature: paper
 * @citelens-layer: adapter-in
 * @citelens-pattern: RestController
 * @citelens-role: 패싯·인용 허브 Materialized View 무중단 리프레시 수동 트리거 REST 컨트롤러
 * @citelens-reqs: FR-101, NFR-08
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-AIN-004.md
 * @citelens-depends-on: CL-PPR-PIN-003, CL-SHR-CFG-003, CL-SHR-DOM-002, CL-SHR-DOM-003
 * @citelens-endpoints: POST /api/v1/admin/views/refresh
 */
package com.citelens.paper.adapter.in.web;

import com.citelens.paper.application.port.in.RefreshMaterializedViewsUseCase;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/views")
public class MaterializedViewAdminController {
    private final RefreshMaterializedViewsUseCase refreshUseCase;
    private final CiteLensRuntimeProperties properties;

    public MaterializedViewAdminController(
            RefreshMaterializedViewsUseCase refreshUseCase,
            CiteLensRuntimeProperties properties
    ) {
        this.refreshUseCase = refreshUseCase;
        this.properties = properties;
    }

    @PostMapping("/refresh")
    public RefreshMaterializedViewsUseCase.Result refresh() {
        if (properties.ingestion() == null || !properties.ingestion().manualTriggerEnabled()) {
            throw new DomainException(ErrorCode.FORBIDDEN, "Manual materialized view refresh is disabled");
        }
        return refreshUseCase.refreshAll();
    }
}
