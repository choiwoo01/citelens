/*
 * @citelens-id: CL-PPR-POU-001
 * @citelens-feature: paper
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: 논문 검색 SQL 조회 아웃바운드 포트(CQRS Read Port)
 * @citelens-reqs: FR-101, NFR-01
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-POU-001.md
 * @citelens-depends-on: CL-PPR-DOM-009, CL-PPR-DOM-010
 */
package com.citelens.paper.application.port.out;

import com.citelens.paper.domain.PaperFilterCriteria;
import com.citelens.paper.domain.PaperSummaryView;
import java.util.List;

public interface PaperSearchQueryPort {
    List<PaperSummaryView> search(PaperFilterCriteria criteria, int fetchLimit);
}
