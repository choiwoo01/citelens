/*
 * @citelens-id: CL-PPR-APP-001
 * @citelens-feature: paper
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: 고급 필터 검색 및 limit+1 Keyset 커서 생성 유스케이스 핸들러
 * @citelens-reqs: FR-101, NFR-01
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-APP-001.md
 * @citelens-depends-on: CL-PPR-DOM-007, CL-PPR-DOM-008, CL-PPR-DOM-009, CL-PPR-DOM-010, CL-PPR-PIN-001, CL-PPR-POU-001
 */
package com.citelens.paper.application.service;

import com.citelens.paper.application.port.in.SearchPapersUseCase;
import com.citelens.paper.application.port.out.PaperSearchQueryPort;
import com.citelens.paper.domain.KeysetCursor;
import com.citelens.paper.domain.PaperFilterCriteria;
import com.citelens.paper.domain.PaperSortBy;
import com.citelens.paper.domain.PaperSummaryView;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SearchPapersQueryHandler implements SearchPapersUseCase {
    private final PaperSearchQueryPort queryPort;

    public SearchPapersQueryHandler(PaperSearchQueryPort queryPort) {
        this.queryPort = queryPort;
    }

    @Override
    @Transactional(readOnly = true)
    public Result execute(PaperFilterCriteria criteria) {
        List<PaperSummaryView> fetched = queryPort.search(criteria, criteria.limit() + 1);
        boolean hasNext = fetched.size() > criteria.limit();
        List<PaperSummaryView> page = hasNext ? fetched.subList(0, criteria.limit()) : fetched;
        String nextCursor = null;
        if (hasNext && !page.isEmpty()) {
            PaperSummaryView last = page.get(page.size() - 1);
            nextCursor = new KeysetCursor(extractSortValue(criteria.sortBy(), last), last.paperId().value()).encode();
        }
        return new Result(List.copyOf(page), nextCursor, hasNext);
    }

    private String extractSortValue(PaperSortBy sortBy, PaperSummaryView item) {
        return switch (sortBy) {
            case CITATION_COUNT -> Integer.toString(item.citationCount());
            case INFLUENTIAL_CITATIONS -> Integer.toString(item.influentialCitations());
            case CITATION_ACCELERATION -> item.citationAcceleration().toPlainString();
            case PUBLISHED_DATE -> item.publishedDate() != null
                    ? item.publishedDate().toString()
                    : "1900-01-01";
            case FWCI -> item.fwci() != null ? item.fwci().toPlainString() : "-1.0";
        };
    }
}
