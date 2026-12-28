/*
 * @citelens-id: CL-TRE-DOM-010
 * @citelens-feature: dependencytree
 * @citelens-layer: domain
 * @citelens-pattern: DomainService
 * @citelens-role: 가지치기 DAG 대상 Search Path Count(SPC) 위상 DP 연속 주경로(1~5편) 추출기
 * @citelens-reqs: FR-303, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-DOM-010.md
 * @citelens-depends-on: CL-TRE-DOM-004
 */
package com.citelens.dependencytree.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeSet;

public class MainPathAnalyzer {
    private static final int MAX_ANALYSIS_NODES = 250;
    private static final int MAX_ANALYSIS_EDGES = 1_000;
    private static final int MAX_MAIN_PATH_PAPERS = 5;
    private static final double SPC_CAP = 1.0e15;

    public List<Long> extractMainPath(DependencyTreeGraph graph) {
        if (graph == null || graph.nodes().isEmpty()) {
            return List.of();
        }
        long seedId = graph.seedPaperId();
        List<Long> allIds = selectAnalysisNodeIds(graph.nodes(), seedId);
        Set<Long> nodeSet = new HashSet<>(allIds);
        Map<Long, List<Long>> forward = new HashMap<>();
        Map<Long, List<Long>> backward = new HashMap<>();
        Map<Long, Integer> inDegree = new HashMap<>();
        for (Long id : nodeSet) {
            forward.put(id, new ArrayList<>());
            backward.put(id, new ArrayList<>());
            inDegree.put(id, 0);
        }
        int edgeCount = populateEdges(graph.edges(), nodeSet, forward, backward, inDegree);
        if (edgeCount == 0) {
            return nodeSet.contains(seedId) ? List.of(seedId) : List.of(allIds.get(0));
        }
        List<Long> topo = topologicalSort(allIds, forward, inDegree);
        if (topo.size() < nodeSet.size()) {
            return nodeSet.contains(seedId) ? List.of(seedId) : List.of();
        }
        Map<Long, Double> nMinus = computePathCounts(topo, backward);
        List<Long> reversedTopo = new ArrayList<>(topo);
        Collections.reverse(reversedTopo);
        Map<Long, Double> nPlus = computePathCounts(reversedTopo, forward);

        List<Long> bestPath = findHighestSpcPath(topo, forward, nMinus, nPlus, seedId);
        if (bestPath.isEmpty()) {
            bestPath = findHighestSpcPath(topo, forward, nMinus, nPlus, -1L);
        }
        return bestPath.isEmpty() ? List.of() : capToContiguousWindow(bestPath, seedId, nMinus, nPlus);
    }

    private List<Long> selectAnalysisNodeIds(List<DependencyTreeGraph.TreeNode> nodes, long seedId) {
        TreeSet<Long> sorted = new TreeSet<>();
        for (DependencyTreeGraph.TreeNode n : nodes) {
            sorted.add(n.paperId());
        }
        List<Long> selected = new ArrayList<>(Math.min(MAX_ANALYSIS_NODES, sorted.size()));
        if (sorted.remove(seedId)) {
            selected.add(seedId);
        }
        for (Long id : sorted) {
            if (selected.size() >= MAX_ANALYSIS_NODES) {
                break;
            }
            selected.add(id);
        }
        selected.sort(Long::compareTo);
        return selected;
    }

    private int populateEdges(
            List<DependencyTreeGraph.TreeEdge> edges, Set<Long> nodeSet,
            Map<Long, List<Long>> forward, Map<Long, List<Long>> backward, Map<Long, Integer> inDegree
    ) {
        int edgeCount = 0;
        Set<String> seenEdges = new HashSet<>();
        for (DependencyTreeGraph.TreeEdge e : edges) {
            if (edgeCount >= MAX_ANALYSIS_EDGES) {
                break;
            }
            long from = e.citedPaperId();
            long to = e.citingPaperId();
            if (from == to || !nodeSet.contains(from) || !nodeSet.contains(to) || !seenEdges.add(from + "->" + to)) {
                continue;
            }
            forward.get(from).add(to);
            backward.get(to).add(from);
            inDegree.merge(to, 1, Integer::sum);
            edgeCount++;
        }
        forward.values().forEach(list -> list.sort(Long::compareTo));
        backward.values().forEach(list -> list.sort(Long::compareTo));
        return edgeCount;
    }

    private List<Long> topologicalSort(
            List<Long> allIds, Map<Long, List<Long>> forward, Map<Long, Integer> inDegree
    ) {
        PriorityQueue<Long> queue = new PriorityQueue<>();
        for (Long id : allIds) {
            if (inDegree.getOrDefault(id, 0) == 0) {
                queue.add(id);
            }
        }
        List<Long> topo = new ArrayList<>(allIds.size());
        while (!queue.isEmpty()) {
            long u = queue.poll();
            topo.add(u);
            for (long v : forward.get(u)) {
                if (inDegree.merge(v, -1, Integer::sum) == 0) {
                    queue.add(v);
                }
            }
        }
        return topo;
    }

    private Map<Long, Double> computePathCounts(List<Long> order, Map<Long, List<Long>> predecessors) {
        Map<Long, Double> counts = new HashMap<>();
        for (long u : order) {
            List<Long> preds = predecessors.get(u);
            if (preds.isEmpty()) {
                counts.put(u, 1.0);
                continue;
            }
            double sum = 0.0;
            for (long p : preds) {
                sum = Math.min(SPC_CAP, sum + counts.getOrDefault(p, 0.0));
            }
            counts.put(u, Math.max(1.0, sum));
        }
        return counts;
    }

    private List<Long> findHighestSpcPath(
            List<Long> topo, Map<Long, List<Long>> forward,
            Map<Long, Double> nMinus, Map<Long, Double> nPlus, long mustIncludeId
    ) {
        Map<Long, Double> bestScore = new HashMap<>();
        Map<Long, Long> prevNode = new HashMap<>();
        Map<Long, Boolean> hasTarget = new HashMap<>();
        for (long u : topo) {
            bestScore.put(u, 0.0);
            hasTarget.put(u, mustIncludeId < 0 || u == mustIncludeId);
        }
        for (long u : topo) {
            double uScore = bestScore.get(u);
            boolean uHit = hasTarget.get(u);
            for (long v : forward.get(u)) {
                double candidate = uScore + Math.min(SPC_CAP, nMinus.getOrDefault(u, 1.0) * nPlus.getOrDefault(v, 1.0));
                boolean vHit = uHit || (mustIncludeId >= 0 && v == mustIncludeId);
                boolean prevHit = hasTarget.getOrDefault(v, false);
                Long currentPrev = prevNode.get(v);
                boolean better = (vHit && !prevHit)
                        || (vHit == prevHit && candidate > bestScore.get(v))
                        || (vHit == prevHit && candidate == bestScore.get(v) && (currentPrev == null || u < currentPrev));
                if (better) {
                    bestScore.put(v, candidate);
                    prevNode.put(v, u);
                    hasTarget.put(v, vHit);
                }
            }
        }
        Long bestEnd = topo.stream()
                .filter(u -> mustIncludeId < 0 || Boolean.TRUE.equals(hasTarget.get(u)))
                .max(Comparator.comparingDouble((Long u) -> bestScore.getOrDefault(u, 0.0))
                        .thenComparing(Comparator.reverseOrder()))
                .orElse(null);
        if (bestEnd == null || bestScore.getOrDefault(bestEnd, 0.0) <= 0.0) {
            return List.of();
        }
        List<Long> path = new ArrayList<>();
        Set<Long> guard = new HashSet<>();
        for (Long cursor = bestEnd; cursor != null && guard.add(cursor); cursor = prevNode.get(cursor)) {
            path.add(cursor);
        }
        Collections.reverse(path);
        return path;
    }

    private List<Long> capToContiguousWindow(
            List<Long> path, long seedId, Map<Long, Double> nMinus, Map<Long, Double> nPlus
    ) {
        if (path.size() <= MAX_MAIN_PATH_PAPERS) {
            return List.copyOf(path);
        }
        int seedIdx = path.indexOf(seedId);
        int maxStart = path.size() - MAX_MAIN_PATH_PAPERS;
        int bestStart = 0;
        double bestSum = -1.0;
        for (int start = 0; start <= maxStart; start++) {
            int endInclusive = start + MAX_MAIN_PATH_PAPERS - 1;
            if (seedIdx >= 0 && (seedIdx < start || seedIdx > endInclusive)) {
                continue;
            }
            double sum = 0.0;
            for (int i = start; i < endInclusive; i++) {
                sum += Math.min(SPC_CAP, nMinus.getOrDefault(path.get(i), 1.0) * nPlus.getOrDefault(path.get(i + 1), 1.0));
            }
            if (sum > bestSum) {
                bestSum = sum;
                bestStart = start;
            }
        }
        return List.copyOf(path.subList(bestStart, bestStart + MAX_MAIN_PATH_PAPERS));
    }
}
