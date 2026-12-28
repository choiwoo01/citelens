/*
 * @citelens-id: CL-TRE-DOM-002
 * @citelens-feature: dependencytree
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: DB 재귀 CTE 1차 추출 후보 인용 간선 불변 record
 * @citelens-reqs: FR-301
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-DOM-002.md
 * @citelens-depends-on: CL-TRE-DOM-007
 */
package com.citelens.dependencytree.domain;

import java.util.List;

public record CandidateEdge(
        long citingPaperId,
        long citedPaperId,
        int depth,
        boolean isInfluential,
        String intentType,
        double baseEdgeScore,
        CitationStance citationStance,
        List<String> citationContexts
) {
    public CandidateEdge {
        citationStance = citationStance == null ? CitationStance.UNCLASSIFIED : citationStance;
        citationContexts = citationContexts == null ? List.of() : List.copyOf(citationContexts);
    }

    public CandidateEdge(
            long citingPaperId,
            long citedPaperId,
            int depth,
            boolean isInfluential,
            String intentType,
            double baseEdgeScore
    ) {
        this(citingPaperId, citedPaperId, depth, isInfluential, intentType, baseEdgeScore,
                CitationStance.UNCLASSIFIED, List.of());
    }
}
