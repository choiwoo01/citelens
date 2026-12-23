/*
 * @citelens-id: CL-FLT-POU-002
 * @citelens-feature: filterassist
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: PostgreSQL statement_timeout 가드 기반 고속 Dry-Run 집계 포트
 * @citelens-reqs: FR-202, NFR-01
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-POU-002.md
 * @citelens-depends-on: CL-FLT-DOM-003, CL-FLT-DOM-005, CL-PPR-DOM-012
 */
package com.citelens.filterassist.application.port.out;

import com.citelens.filterassist.domain.FilterAssistPreview;
import com.citelens.filterassist.domain.FilterPresetAst;
import com.citelens.paper.domain.DomainProfile;

public interface FilterDryRunPort {
    FilterAssistPreview.DryRunMetrics executeDryRun(
            FilterPresetAst criteria,
            DomainProfile domainProfile,
            boolean peerReviewedOnly
    );
}
