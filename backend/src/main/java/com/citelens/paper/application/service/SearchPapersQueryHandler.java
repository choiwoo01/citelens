/*
 * @citelens-id: CL-PPR-APP-001
 * @citelens-feature: paper
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: 어휘 Keyset 검색·pgvector+RRF 하이브리드 검색·장애 폴백 유스케이스 핸들러
 * @citelens-reqs: FR-101, NFR-01, NFR-05
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-APP-001.md
 * @citelens-depends-on: CL-PPR-DOM-007, CL-PPR-DOM-008, CL-PPR-DOM-009, CL-PPR-DOM-010, CL-PPR-DOM-018, CL-PPR-DOM-019, CL-PPR-DOM-020, CL-PPR-PIN-001, CL-PPR-POU-001, CL-PPR-POU-002, CL-PPR-POU-003
 */
package com.citelens.paper.application.service;

import com.citelens.paper.application.port.in.SearchPapersUseCase;
import com.citelens.paper.application.port.out.PaperSearchQueryPort;
import com.citelens.paper.application.port.out.PaperVectorSearchPort;
import com.citelens.paper.application.port.out.TextEmbeddingPort;
import com.citelens.paper.domain.EmbeddingVector;
import com.citelens.paper.domain.KeysetCursor;
import com.citelens.paper.domain.PaperFilterCriteria;
import com.citelens.paper.domain.PaperSearchMode;
import com.citelens.paper.domain.PaperSortBy;
import com.citelens.paper.domain.PaperSummaryView;
import com.citelens.paper.domain.ReciprocalRankFusion;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class SearchPapersQueryHandler implements SearchPapersUseCase {
    private static final int MIN_HYBRID_TOP_K = 50;

    private final PaperSearchQueryPort queryPort;
    private final PaperVectorSearchPort vectorSearchPort;
    private final TextEmbeddingPort textEmbeddingPort;
    private final ReciprocalRankFusion reciprocalRankFusion;

    public SearchPapersQueryHandler(
            PaperSearchQueryPort queryPort,
            PaperVectorSearchPort vectorSearchPort,
            TextEmbeddingPort textEmbeddingPort,
            ReciprocalRankFusion reciprocalRankFusion
    ) {
        this.queryPort = queryPort;
        this.vectorSearchPort = vectorSearchPort;
        this.textEmbeddingPort = textEmbeddingPort;
        this.reciprocalRankFusion = reciprocalRankFusion;
    }

    @Override
    public Result execute(PaperFilterCriteria criteria) {
        if (!criteria.hybrid() || criteria.query() == null || criteria.query().isBlank()) {
            return runLexicalKeyset(criteria, PaperSearchMode.LEXICAL);
        }
        // External embedding HTTP call intentionally runs outside any DB transaction.
        Optional<EmbeddingVector> queryVector = textEmbeddingPort.embedQuery(criteria.query());
        if (queryVector.isEmpty()) {
            return runLexicalKeyset(criteria, PaperSearchMode.LEXICAL_FALLBACK);
        }
        int topK = Math.max(criteria.limit() * 3, MIN_HYBRID_TOP_K);
        List<PaperSummaryView> lexical = queryPort.search(criteria.withoutCursor(), topK);
        List<PaperSummaryView> vector = vectorSearchPort.searchByVector(criteria, queryVector.get(), topK);
        List<PaperSummaryView> fused = reciprocalRankFusion.fuse(lexical, vector, criteria.limit());
        return new Result(List.copyOf(fused), null, false, PaperSearchMode.HYBRID_RRF);
    }

    private Result runLexicalKeyset(PaperFilterCriteria criteria, PaperSearchMode mode) {
        List<PaperSummaryView> fetched = queryPort.search(criteria, criteria.limit() + 1);
        boolean hasNext = fetched.size() > criteria.limit();
        List<PaperSummaryView> page = hasNext ? fetched.subList(0, criteria.limit()) : fetched;
        String nextCursor = null;
        if (hasNext && !page.isEmpty()) {
            PaperSummaryView last = page.get(page.size() - 1);
            nextCursor = new KeysetCursor(extractSortValue(criteria.sortBy(), last), last.paperId().value()).encode();
        }
        return new Result(List.copyOf(page), nextCursor, hasNext, mode);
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
