/*
 * @citelens-id: CL-TRE-DOM-004
 * @citelens-feature: dependencytree
 * @citelens-layer: domain
 * @citelens-pattern: DomainAggregate
 * @citelens-role: 선행 의존성 트리 DAG 결과(조상 철회·우려·프리프린트 집계 포함) 불변 record
 * @citelens-reqs: FR-301, FR-302, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-DOM-004.md
 * @citelens-depends-on: CL-PPR-DOM-004, CL-PPR-DOM-013, CL-PPR-DOM-014, CL-TRE-DOM-001, CL-TRE-DOM-006, CL-TRE-DOM-007
 */
package com.citelens.dependencytree.domain;

import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.VenueTier;
import java.math.BigDecimal;
import java.util.List;

public record DependencyTreeGraph(
        long seedPaperId,
        TreeMeta meta,
        List<TreeNode> nodes,
        List<TreeEdge> edges
) {
    public DependencyTreeGraph {
        nodes = nodes == null ? List.of() : List.copyOf(nodes);
        edges = edges == null ? List.of() : List.copyOf(edges);
    }

    public DependencyTreeGraph withCacheHit(boolean hit) {
        TreeMeta updated = new TreeMeta(
                meta.requestedHops(), meta.maxNodes(), meta.totalNodes(), meta.cycleRemovedCount(),
                meta.retractedAncestorCount(), meta.concernAncestorCount(), meta.preprintAncestorCount(),
                meta.partialGraph(), hit, meta.direction(), meta.truncationReasons(), meta.mainPathPaperIds()
        );
        return new DependencyTreeGraph(seedPaperId, updated, nodes, edges);
    }

    public DependencyTreeGraph withMainPath(List<Long> mainPathPaperIds) {
        TreeMeta updated = new TreeMeta(
                meta.requestedHops(), meta.maxNodes(), meta.totalNodes(), meta.cycleRemovedCount(),
                meta.retractedAncestorCount(), meta.concernAncestorCount(), meta.preprintAncestorCount(),
                meta.partialGraph(), meta.cacheHit(), meta.direction(), meta.truncationReasons(), mainPathPaperIds
        );
        return new DependencyTreeGraph(seedPaperId, updated, nodes, edges);
    }

    public record TreeMeta(
            int requestedHops,
            int maxNodes,
            int totalNodes,
            int cycleRemovedCount,
            int retractedAncestorCount,
            int concernAncestorCount,
            int preprintAncestorCount,
            boolean partialGraph,
            boolean cacheHit,
            TreeDirection direction,
            List<String> truncationReasons,
            List<Long> mainPathPaperIds
    ) {
        public TreeMeta {
            direction = direction == null ? TreeDirection.BACKWARD : direction;
            truncationReasons = truncationReasons == null ? List.of() : List.copyOf(truncationReasons);
            mainPathPaperIds = mainPathPaperIds == null ? List.of() : List.copyOf(mainPathPaperIds);
        }

        public TreeMeta(
                int requestedHops, int maxNodes, int totalNodes, int cycleRemovedCount,
                int retractedAncestorCount, int concernAncestorCount, int preprintAncestorCount,
                boolean partialGraph, boolean cacheHit, TreeDirection direction
        ) {
            this(requestedHops, maxNodes, totalNodes, cycleRemovedCount, retractedAncestorCount,
                    concernAncestorCount, preprintAncestorCount, partialGraph, cacheHit, direction,
                    List.of(), List.of());
        }
    }

    public record TreeNode(
            long paperId,
            String title,
            int publishedYear,
            VenueTier venueTier,
            ReviewStatus reviewStatus,
            DocumentType documentType,
            BigDecimal fwci,
            int depth,
            int readingOrderRank,
            boolean hasCode,
            int influentialCitations
    ) {}

    public record TreeEdge(
            long citingPaperId,
            long citedPaperId,
            TreeEdgeRole edgeRole,
            double weight,
            String dependencyReason,
            boolean isInfluential,
            CitationStance citationStance,
            List<String> citationContexts
    ) {
        public TreeEdge {
            citationStance = citationStance == null ? CitationStance.UNCLASSIFIED : citationStance;
            citationContexts = citationContexts == null ? List.of() : List.copyOf(citationContexts);
        }

        public TreeEdge(
                long citingPaperId, long citedPaperId, TreeEdgeRole edgeRole,
                double weight, String dependencyReason, boolean isInfluential
        ) {
            this(citingPaperId, citedPaperId, edgeRole, weight, dependencyReason, isInfluential,
                    CitationStance.UNCLASSIFIED, List.of());
        }
    }
}
