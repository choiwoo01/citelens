/*
 * @citelens-id: CL-TRE-POU-001
 * @citelens-feature: dependencytree
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: WITH RECURSIVE ... CYCLE 기반 후보 서브그래프·공통 인용 조회 포트
 * @citelens-reqs: FR-301, FR-302, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-POU-001.md
 * @citelens-depends-on: CL-SHR-DOM-001, CL-TRE-DOM-002, CL-TRE-DOM-003, CL-TRE-DOM-006
 */
package com.citelens.dependencytree.application.port.out;

import com.citelens.dependencytree.domain.CandidateEdge;
import com.citelens.dependencytree.domain.CandidateNode;
import com.citelens.dependencytree.domain.TreeDirection;
import com.citelens.shared.domain.PaperId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface CitationSubgraphQueryPort {
    Optional<CandidateSubgraph> fetchCandidateSubgraph(PaperId seedPaperId, int hops, TreeDirection direction);

    record CandidateSubgraph(
            CandidateNode seed,
            Map<Long, CandidateNode> candidates,
            List<CandidateEdge> edges,
            Map<Long, Integer> coCitationCounts,
            boolean hubPruned,
            boolean depthLimitReached
    ) {
        public CandidateSubgraph(
                CandidateNode seed,
                Map<Long, CandidateNode> candidates,
                List<CandidateEdge> edges,
                Map<Long, Integer> coCitationCounts
        ) {
            this(seed, candidates, edges, coCitationCounts, false, false);
        }
    }
}
