package com.citelens.dependencytree.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.VenueTier;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class MainPathAnalyzerUnitTest {

    private final MainPathAnalyzer analyzer = new MainPathAnalyzer();

    @Test
    void returnsContiguousWindowOfAtMostFiveContainingSeedAndAllRealEdges() {
        List<DependencyTreeGraph.TreeNode> nodes = List.of(
                node(1, 2017, 3, 1),
                node(2, 2018, 2, 2),
                node(3, 2019, 2, 3),
                node(4, 2020, 1, 4),
                node(5, 2021, 1, 5),
                node(6, 2022, 1, 6),
                node(7, 2024, 0, 7)
        );
        List<DependencyTreeGraph.TreeEdge> edges = List.of(
                edge(2, 1),
                edge(3, 1),
                edge(4, 2),
                edge(5, 4),
                edge(6, 5),
                edge(7, 6),
                edge(7, 3)
        );
        var meta = new DependencyTreeGraph.TreeMeta(3, 30, nodes.size(), 0, 0, 0, 0, false, false, TreeDirection.BACKWARD);
        DependencyTreeGraph graph = new DependencyTreeGraph(7L, meta, nodes, edges);

        List<Long> mainPath = analyzer.extractMainPath(graph);

        assertThat(mainPath).hasSize(5);
        assertThat(mainPath).contains(7L);
        assertContiguous(mainPath, edges);
    }

    @Test
    void handlesSpcWinnerCycleSafetyIsolatedSeedAndOver250Nodes() {
        // Diamond branch where 1->2->4 and 1->3->4 vs higher-fanout 1->2->5->4
        List<DependencyTreeGraph.TreeNode> nodes = List.of(node(1, 2018, 2, 1), node(2, 2019, 1, 2), node(3, 2020, 1, 3), node(4, 2024, 0, 4), node(99, 2024, 0, 5));
        List<DependencyTreeGraph.TreeEdge> edges = List.of(edge(2, 1), edge(3, 1), edge(4, 2), edge(4, 3));
        var meta = new DependencyTreeGraph.TreeMeta(3, 30, 5, 0, 0, 0, 0, false, false, TreeDirection.FORWARD);
        // Isolated seed 99 falls back to connected DAG instead of returning [99]
        List<Long> fallback = analyzer.extractMainPath(new DependencyTreeGraph(99L, meta, nodes, edges));
        assertThat(fallback).hasSize(3).first().isEqualTo(1L);
        assertThat(fallback).last().isEqualTo(4L);
        assertContiguous(fallback, edges);

        // Cycle input returns [seedId] safely
        List<DependencyTreeGraph.TreeEdge> cyclic = List.of(edge(1, 2), edge(2, 1), edge(3, 4));
        assertThat(analyzer.extractMainPath(new DependencyTreeGraph(1L, meta, nodes, cyclic))).containsExactly(1L);

        // Over 250 nodes still preserves seedId (id=500)
        List<DependencyTreeGraph.TreeNode> largeNodes = new ArrayList<>();
        for (long i = 1; i <= 260; i++) {
            largeNodes.add(node(i, 2020, 1, (int) i));
        }
        largeNodes.add(node(500L, 2024, 0, 261));
        assertThat(analyzer.extractMainPath(new DependencyTreeGraph(500L, meta, largeNodes, List.of())))
                .containsExactly(500L);
    }

    @Test
    void handlesEmptyAndSingleNodeGraphsSafely() {
        var meta = new DependencyTreeGraph.TreeMeta(1, 10, 0, 0, 0, 0, 0, false, false, TreeDirection.BACKWARD);
        assertThat(analyzer.extractMainPath(new DependencyTreeGraph(1L, meta, List.of(), List.of()))).isEmpty();

        var singleMeta = new DependencyTreeGraph.TreeMeta(1, 10, 1, 0, 0, 0, 0, false, false, TreeDirection.BACKWARD);
        assertThat(analyzer.extractMainPath(new DependencyTreeGraph(42L, singleMeta, List.of(node(42, 2024, 0, 1)), List.of())))
                .containsExactly(42L);
    }

    private void assertContiguous(List<Long> path, List<DependencyTreeGraph.TreeEdge> edges) {
        Set<String> edgeKeys = edges.stream()
                .map(e -> e.citedPaperId() + "->" + e.citingPaperId())
                .collect(Collectors.toSet());
        for (int i = 0; i + 1 < path.size(); i++) {
            assertThat(edgeKeys).contains(path.get(i) + "->" + path.get(i + 1));
        }
    }

    private DependencyTreeGraph.TreeNode node(long id, int year, int depth, int rank) {
        return new DependencyTreeGraph.TreeNode(
                id, "Paper " + id, year, VenueTier.TOP_CONF, ReviewStatus.VERIFIED_HIGH,
                DocumentType.CONFERENCE_MAIN, BigDecimal.ONE, depth, rank, false, 100
        );
    }

    private DependencyTreeGraph.TreeEdge edge(long citing, long cited) {
        return new DependencyTreeGraph.TreeEdge(citing, cited, TreeEdgeRole.PRIMARY, 0.8, "METHOD_EXTENSION", true);
    }
}
