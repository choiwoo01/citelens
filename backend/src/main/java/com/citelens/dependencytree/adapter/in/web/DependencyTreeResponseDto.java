/*
 * @citelens-id: CL-TRE-AIN-001
 * @citelens-feature: dependencytree
 * @citelens-layer: adapter-in
 * @citelens-pattern: ResponseDtoRecord
 * @citelens-role: DependencyTreeResponse OpenAPI 1:1 매핑 응답 DTO 및 명시적 Mapper
 * @citelens-reqs: FR-301, FR-302
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-AIN-001.md
 * @citelens-depends-on: CL-TRE-DOM-004
 */
package com.citelens.dependencytree.adapter.in.web;

import com.citelens.dependencytree.domain.DependencyTreeGraph;
import java.math.BigDecimal;
import java.util.List;

public record DependencyTreeResponseDto(
        long seedPaperId,
        TreeMetaDto meta,
        List<TreeNodeDto> nodes,
        List<TreeEdgeDto> edges
) {
    public static DependencyTreeResponseDto from(DependencyTreeGraph g) {
        var m = g.meta();
        return new DependencyTreeResponseDto(
                g.seedPaperId(),
                new TreeMetaDto(
                        m.requestedHops(), m.maxNodes(), m.totalNodes(), m.cycleRemovedCount(),
                        m.retractedAncestorCount(), m.concernAncestorCount(), m.preprintAncestorCount(),
                        m.partialGraph(), m.cacheHit(), m.direction().name(),
                        m.truncationReasons(), m.mainPathPaperIds()
                ),
                g.nodes().stream().map(TreeNodeDto::from).toList(),
                g.edges().stream().map(TreeEdgeDto::from).toList()
        );
    }

    public record TreeMetaDto(
            int requestedHops,
            int maxNodes,
            int totalNodes,
            int cycleRemovedCount,
            int retractedAncestorCount,
            int concernAncestorCount,
            int preprintAncestorCount,
            boolean partialGraph,
            boolean cacheHit,
            String direction,
            List<String> truncationReasons,
            List<Long> mainPathPaperIds
    ) {}

    public record TreeNodeDto(
            long paperId,
            String title,
            int publishedYear,
            String venueTier,
            String reviewStatus,
            String documentType,
            BigDecimal fwci,
            int depth,
            int readingOrderRank,
            boolean hasCode,
            int influentialCitations
    ) {
        static TreeNodeDto from(DependencyTreeGraph.TreeNode n) {
            return new TreeNodeDto(
                    n.paperId(), n.title(), n.publishedYear(), n.venueTier().name(),
                    n.reviewStatus().name(), n.documentType().name(), n.fwci(),
                    n.depth(), n.readingOrderRank(), n.hasCode(), n.influentialCitations()
            );
        }
    }

    public record TreeEdgeDto(
            long citingPaperId,
            long citedPaperId,
            String edgeRole,
            double weight,
            String dependencyReason,
            boolean isInfluential,
            String citationStance,
            List<String> citationContexts
    ) {
        static TreeEdgeDto from(DependencyTreeGraph.TreeEdge e) {
            return new TreeEdgeDto(
                    e.citingPaperId(), e.citedPaperId(), e.edgeRole().name(),
                    e.weight(), e.dependencyReason(), e.isInfluential(),
                    e.citationStance().name(), e.citationContexts()
            );
        }
    }
}
