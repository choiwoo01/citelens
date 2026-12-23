/*
 * @citelens-id: CL-PPR-PIN-001
 * @citelens-feature: paper
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: 고급 필터 및 Keyset 페이징 논문 검색 유스케이스 포트
 * @citelens-reqs: FR-101, NFR-01
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-PIN-001.md
 * @citelens-depends-on: CL-PPR-DOM-009, CL-PPR-DOM-010, CL-PPR-DOM-020
 */
package com.citelens.paper.application.port.in;

import com.citelens.paper.domain.PaperFilterCriteria;
import com.citelens.paper.domain.PaperSearchMode;
import com.citelens.paper.domain.PaperSummaryView;
import java.util.List;

public interface SearchPapersUseCase {
    Result execute(PaperFilterCriteria criteria);

    record Result(
            List<PaperSummaryView> items,
            String nextCursor,
            boolean hasNext,
            PaperSearchMode searchMode
    ) {
        public Result(List<PaperSummaryView> items, String nextCursor, boolean hasNext) {
            this(items, nextCursor, hasNext, PaperSearchMode.LEXICAL);
        }
    }
}
