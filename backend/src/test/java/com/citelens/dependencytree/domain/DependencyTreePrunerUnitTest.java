package com.citelens.dependencytree.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.VenueTier;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DependencyTreePrunerUnitTest {

    private final DependencyTreePruner pruner = new DependencyTreePruner();

    @Test
    void removesCyclesCapsNodesLabelsRolesAndCountsIntegrityWarnings() {
        CandidateNode seed = node(1, 2025, ReviewStatus.VERIFIED_HIGH, 50, 0);
        CandidateNode h1Bridge = node(2, 2022, ReviewStatus.PREPRINT, 100, 1);
        CandidateNode h1Peer = node(3, 2023, ReviewStatus.VERIFIED_HIGH, 200, 1);
        CandidateNode h2Retracted = node(4, 2020, ReviewStatus.RETRACTED, 300, 2);
        CandidateNode h2Concern = node(5, 2021, ReviewStatus.CONCERN_FLAGGED, 250, 2);

        Map<Long, CandidateNode> candidates = Map.of(
                2L, h1Bridge, 3L, h1Peer, 4L, h2Retracted, 5L, h2Concern
        );
        List<CandidateEdge> edges = List.of(
                new CandidateEdge(1, 2, 1, true, "METHODOLOGY", 0.9),
                new CandidateEdge(1, 3, 1, true, "RESULT", 0.8),
                // Reverse cycle edge: older node citing newer seed must be removed
                new CandidateEdge(2, 1, 2, false, "BACKGROUND", 0.2),
                new CandidateEdge(2, 4, 2, true, "METHODOLOGY", 0.9),
                new CandidateEdge(3, 4, 2, true, "METHODOLOGY", 0.8),
                new CandidateEdge(3, 5, 2, true, "RESULT", 0.85)
        );
        Map<Long, Integer> coCitations = Map.of(4L, 2, 5L, 1);

        DependencyTreeGraph graph = pruner.prune(seed, candidates, edges, coCitations, 3, 30);

        assertThat(graph.meta().totalNodes()).isEqualTo(5);
        assertThat(graph.meta().cycleRemovedCount()).isEqualTo(1);
        assertThat(graph.meta().retractedAncestorCount()).isEqualTo(1);
        assertThat(graph.meta().concernAncestorCount()).isEqualTo(1);
        assertThat(graph.meta().preprintAncestorCount()).isEqualTo(1);

        // Seed always receives highest readingOrderRank (N)
        var seedNode = graph.nodes().stream().filter(n -> n.paperId() == 1).findFirst().orElseThrow();
        assertThat(seedNode.readingOrderRank()).isEqualTo(5);
        assertThat(seedNode.depth()).isZero();

        // Retracted node 4 has both PRIMARY and CROSS_LINK incoming edges
        var edgesTo4 = graph.edges().stream().filter(e -> e.citedPaperId() == 4).toList();
        assertThat(edgesTo4).hasSize(2);
        assertThat(edgesTo4).anyMatch(e -> e.edgeRole() == TreeEdgeRole.PRIMARY);
        assertThat(edgesTo4).anyMatch(e -> e.edgeRole() == TreeEdgeRole.CROSS_LINK);
    }

    @Test
    void enforcesMaxNodesCapWhileKeepingSeed() {
        CandidateNode seed = node(1, 2025, ReviewStatus.VERIFIED_HIGH, 10, 0);
        Map<Long, CandidateNode> cands = Map.of(
                2L, node(2, 2022, ReviewStatus.VERIFIED_HIGH, 100, 1),
                3L, node(3, 2022, ReviewStatus.VERIFIED_HIGH, 90, 1),
                4L, node(4, 2022, ReviewStatus.VERIFIED_HIGH, 80, 1),
                5L, node(5, 2022, ReviewStatus.VERIFIED_HIGH, 70, 1),
                6L, node(6, 2022, ReviewStatus.VERIFIED_HIGH, 60, 1)
        );
        List<CandidateEdge> edges = List.of(
                new CandidateEdge(1, 2, 1, true, "METHODOLOGY", 0.9),
                new CandidateEdge(1, 3, 1, true, "METHODOLOGY", 0.8),
                new CandidateEdge(1, 4, 1, false, "BACKGROUND", 0.5),
                new CandidateEdge(1, 5, 1, false, "BACKGROUND", 0.4),
                new CandidateEdge(1, 6, 1, false, "BACKGROUND", 0.3)
        );
        DependencyTreeGraph graph = pruner.prune(seed, cands, edges, Map.of(), 2, 3);
        assertThat(graph.meta().totalNodes()).isEqualTo(3);
        assertThat(graph.nodes()).anyMatch(n -> n.paperId() == 1);
    }

    private CandidateNode node(long id, int year, ReviewStatus status, int infCit, int depth) {
        return new CandidateNode(
                id, "Paper " + id, LocalDate.of(year, 1, 1), year,
                VenueTier.TOP_CONF, status, DocumentType.CONFERENCE_MAIN,
                BigDecimal.valueOf(2.0), true, infCit, depth
        );
    }
}
