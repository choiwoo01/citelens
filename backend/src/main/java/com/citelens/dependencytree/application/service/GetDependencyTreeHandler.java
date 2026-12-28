/*
 * @citelens-id: CL-TRE-APP-001
 * @citelens-feature: dependencytree
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: 캐시 조회·재귀 CTE 추출·2단계 가지치기·DAG 투영 유스케이스 핸들러
 * @citelens-reqs: FR-301, FR-302, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-APP-001.md
 * @citelens-depends-on: CL-SHR-DOM-001, CL-SHR-DOM-002, CL-SHR-DOM-003, CL-TRE-DOM-004, CL-TRE-DOM-005, CL-TRE-DOM-006, CL-TRE-DOM-010, CL-TRE-PIN-001, CL-TRE-POU-001, CL-TRE-POU-002
 */
package com.citelens.dependencytree.application.service;

import com.citelens.dependencytree.application.port.in.GetDependencyTreeUseCase;
import com.citelens.dependencytree.application.port.out.CitationSubgraphQueryPort;
import com.citelens.dependencytree.application.port.out.DependencyTreeCachePort;
import com.citelens.dependencytree.domain.DependencyTreeGraph;
import com.citelens.dependencytree.domain.DependencyTreePruner;
import com.citelens.dependencytree.domain.MainPathAnalyzer;
import com.citelens.dependencytree.domain.TreeDirection;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.shared.domain.PaperId;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetDependencyTreeHandler implements GetDependencyTreeUseCase {
    private final CitationSubgraphQueryPort subgraphQueryPort;
    private final DependencyTreeCachePort cachePort;
    private final DependencyTreePruner pruner;
    private final MainPathAnalyzer mainPathAnalyzer;

    public GetDependencyTreeHandler(
            CitationSubgraphQueryPort subgraphQueryPort,
            DependencyTreeCachePort cachePort,
            DependencyTreePruner pruner,
            MainPathAnalyzer mainPathAnalyzer
    ) {
        this.subgraphQueryPort = subgraphQueryPort;
        this.cachePort = cachePort;
        this.pruner = pruner;
        this.mainPathAnalyzer = mainPathAnalyzer;
    }

    @Override
    @Transactional(readOnly = true)
    public DependencyTreeGraph execute(PaperId seedPaperId, int hops, int maxNodes, TreeDirection direction) {
        if (hops < 1 || hops > 3) {
            throw new DomainException(ErrorCode.INVALID_REQUEST, "hops must be between 1 and 3");
        }
        if (maxNodes < 5 || maxNodes > 50) {
            throw new DomainException(ErrorCode.INVALID_REQUEST, "maxNodes must be between 5 and 50");
        }
        TreeDirection dir = direction == null ? TreeDirection.BACKWARD : direction;
        Optional<DependencyTreeGraph> cached = cachePort.get(seedPaperId.value(), hops, maxNodes, dir);
        if (cached.isPresent()) {
            return cached.get().withCacheHit(true);
        }
        CitationSubgraphQueryPort.CandidateSubgraph sub = subgraphQueryPort.fetchCandidateSubgraph(seedPaperId, hops, dir)
                .orElseThrow(() -> new DomainException(
                        ErrorCode.PAPER_NOT_FOUND,
                        "Seed paper not found for paperId=" + seedPaperId.value()
                ));
        DependencyTreeGraph pruned = pruner.prune(
                sub.seed(), sub.candidates(), sub.edges(), sub.coCitationCounts(),
                hops, maxNodes, dir, sub.hubPruned(), sub.depthLimitReached()
        );
        DependencyTreeGraph graph = pruned.withMainPath(mainPathAnalyzer.extractMainPath(pruned));
        cachePort.put(seedPaperId.value(), hops, maxNodes, dir, graph);
        return graph;
    }
}
