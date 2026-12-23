/*
 * @citelens-id: CL-PPR-DOM-018
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: DomainPolicy
 * @citelens-role: 순수 Java 21 k=60 Reciprocal Rank Fusion(RRF) 어휘·벡터 순위 융합기
 * @citelens-reqs: FR-101, NFR-01
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-018.md
 * @citelens-depends-on: CL-PPR-DOM-010
 */
package com.citelens.paper.domain;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReciprocalRankFusion {
    public static final int DEFAULT_K = 60;

    private final int smoothingK;

    public ReciprocalRankFusion() {
        this(DEFAULT_K);
    }

    public ReciprocalRankFusion(int smoothingK) {
        if (smoothingK < 1) {
            throw new IllegalArgumentException("RRF smoothingK must be >= 1");
        }
        this.smoothingK = smoothingK;
    }

    public List<PaperSummaryView> fuse(
            List<PaperSummaryView> lexicalRanked,
            List<PaperSummaryView> vectorRanked,
            int limit
    ) {
        if (limit < 1) {
            throw new IllegalArgumentException("RRF limit must be >= 1");
        }
        Map<Long, PaperSummaryView> byId = new HashMap<>();
        Map<Long, Double> scores = new HashMap<>();
        accumulate(lexicalRanked, byId, scores);
        accumulate(vectorRanked, byId, scores);

        return byId.values().stream()
                .sorted(Comparator
                        .comparingDouble((PaperSummaryView p) -> scores.getOrDefault(p.paperId().value(), 0.0))
                        .reversed()
                        .thenComparing(PaperSummaryView::citationCount, Comparator.reverseOrder())
                        .thenComparingLong(p -> -p.paperId().value()))
                .limit(limit)
                .toList();
    }

    private void accumulate(
            List<PaperSummaryView> ranked,
            Map<Long, PaperSummaryView> byId,
            Map<Long, Double> scores
    ) {
        if (ranked == null || ranked.isEmpty()) {
            return;
        }
        for (int i = 0; i < ranked.size(); i++) {
            PaperSummaryView item = ranked.get(i);
            long id = item.paperId().value();
            byId.putIfAbsent(id, item);
            scores.merge(id, 1.0 / (smoothingK + (i + 1)), Double::sum);
        }
    }
}
