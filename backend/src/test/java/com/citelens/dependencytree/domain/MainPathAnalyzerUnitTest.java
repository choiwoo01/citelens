package com.citelens.dependencytree.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.VenueTier;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class MainPathAnalyzerUnitTest {

    private final MainPathAnalyzer analyzer = new MainPathAnalyzer();

    @Test
    void selectsHighestSpcMainPathTouchingSeedAndCapsToFivePapers() {
        List<DependencyTreeGraph.TreeNode> nodes = List.of(
                node(1, 2017, 3, 1),
                node(2, 2018, 2, 2),
                node(3, 2019, 2, 3),
                node(4, 2020, 1, 4),
                node(5, 2021, 1, 5),
                node(6, 2022, 1, 6),
                node(7, 2024, 0, 7)
        );
        // Diamond through 2->4->5->6->7 plus single side branch 1->3->7.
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

        assertThat(mainPath).hasSizeLessThanOrEqualTo(5);
        assertThat(mainPath).first().isEqualTo(1L);
        assertThat(mainPath).last().isEqualTo(7L);
    }

    @Test
    void handlesEmptyAndSingleNodeGraphsSafely() {
        var meta = new DependencyTreeGraph.TreeMeta(1, 10, 0, 0, 0, 0, 0, false, false, TreeDirection.BACKWARD);
        assertThat(analyzer.extractMainPath(new DependencyTreeGraph(1L, meta, List.of(), List.of()))).isEmpty();

        var singleMeta = new DependencyTreeGraph.TreeMeta(1, 10, 1, 0, 0, 0, 0, false, false, TreeDirection.BACKWARD);
        assertThat(analyzer.extractMainPath(new DependencyTreeGraph(42L, singleMeta, List.of(node(42, 2024, 0, 1)), List.of())))
                .containsExactly(42L);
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
