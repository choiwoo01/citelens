/*
 * @citelens-id: CL-TRE-DOM-010
 * @citelens-feature: dependencytree
 * @citelens-layer: domain
 * @citelens-pattern: DomainService
 * @citelens-role: 가지치기 DAG 대상 Search Path Count(SPC) 위상 DP 주경로(3~5편) 추출기
 * @citelens-reqs: FR-303, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-DOM-010.md
 * @citelens-depends-on: CL-TRE-DOM-004
 */
package com.citelens.dependencytree.domain;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

public class MainPathAnalyzer {
    private static final int MAX_ANALYSIS_NODES = 250;
    private static final int MAX_ANALYSIS_EDGES = 1_000;
    private static final int MAX_MAIN_PATH_PAPERS = 5;
    private static final double SPC_CAP = 1.0e15;

    public List<Long> extractMainPath(DependencyTreeGraph graph) {
        if (graph == null || graph.nodes().isEmpty()) {
            return List.of();
        }
        List<Long> allIds = graph.nodes().stream()
                .map(DependencyTreeGraph.TreeNode::paperId)
                .distinct()
                .limit(MAX_ANALYSIS_NODES)
                .toList();
        Set<Long> nodeSet = new HashSet<>(allIds);
        Map<Long, List<Long>> forward = new HashMap<>();
        Map<Long, List<Long>> backward = new HashMap<>();
        Map<Long, Integer> inDegree = new HashMap<>();
        for (Long id : nodeSet) {
            forward.put(id, new ArrayList<>());
            backward.put(id, new ArrayList<>());
            inDegree.put(id, 0);
        }
        int edgeCount = 0;
        Set<String> seenEdges = new HashSet<>();
        for (DependencyTreeGraph.TreeEdge e : graph.edges()) {
            if (edgeCount >= MAX_ANALYSIS_EDGES) {
                break;
            }
            long from = e.citedPaperId();
            long to = e.citingPaperId();
            if (from == to || !nodeSet.contains(from) || !nodeSet.contains(to)) {
                continue;
            }
            if (!seenEdges.add(from + "->" + to)) {
                continue;
            }
            forward.get(from).add(to);
            backward.get(to).add(from);
            inDegree.merge(to, 1, Integer::sum);
            edgeCount++;
        }
        if (edgeCount == 0) {
            return nodeSet.contains(graph.seedPaperId()) ? List.of(graph.seedPaperId()) : List.of(allIds.get(0));
        }

        List<Long> topo = topologicalSort(allIds, forward, inDegree);
        if (topo.isEmpty()) {
            return List.of(graph.seedPaperId());
        }
        Map<Long, Double> nMinus = computePathCounts(topo, backward);
        List<Long> reversedTopo = new ArrayList<>(topo);
        Collections.reverse(reversedTopo);
        Map<Long, Double> nPlus = computePathCounts(reversedTopo, forward);

        long seedId = graph.seedPaperId();
        List<Long> bestPath = findHighestSpcPath(topo, forward, nMinus, nPlus, seedId);
        if (bestPath.isEmpty()) {
            bestPath = findHighestSpcPath(topo, forward, nMinus, nPlus, -1L);
        }
        return capPathLength(bestPath, seedId, nMinus, nPlus);
    }

    private List<Long> topologicalSort(
            List<Long> allIds, Map<Long, List<Long>> forward, Map<Long, Integer> inDegree
    ) {
        Queue<Long> queue = new ArrayDeque<>();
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
                int next = inDegree.merge(v, -1, Integer::sum);
                if (next == 0) {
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
            boolean selfHit = (mustIncludeId < 0) || (u == mustIncludeId);
            bestScore.put(u, 0.0);
            hasTarget.put(u, selfHit);
        }
        for (long u : topo) {
            double uScore = bestScore.get(u);
            boolean uHit = hasTarget.get(u);
            for (long v : forward.get(u)) {
                double spc = Math.min(SPC_CAP, nMinus.getOrDefault(u, 1.0) * nPlus.getOrDefault(v, 1.0));
                double candidate = uScore + spc;
                boolean vHit = uHit || (mustIncludeId >= 0 && v == mustIncludeId);
                boolean prevHit = hasTarget.getOrDefault(v, false);
                if ((vHit && !prevHit) || (vHit == prevHit && candidate > bestScore.get(v))) {
                    bestScore.put(v, candidate);
                    prevNode.put(v, u);
                    hasTarget.put(v, vHit);
                }
            }
        }
        Long bestEnd = topo.stream()
                .filter(u -> mustIncludeId < 0 || Boolean.TRUE.equals(hasTarget.get(u)))
                .max(Comparator.comparingDouble(u -> bestScore.getOrDefault(u, 0.0)))
                .orElse(null);
        if (bestEnd == null || (mustIncludeId >= 0 && bestScore.getOrDefault(bestEnd, 0.0) <= 0.0 && bestEnd != mustIncludeId)) {
            return List.of();
        }
        List<Long> path = new ArrayList<>();
        Long cursor = bestEnd;
        Set<Long> guard = new HashSet<>();
        while (cursor != null && guard.add(cursor)) {
            path.add(cursor);
            cursor = prevNode.get(cursor);
        }
        Collections.reverse(path);
        return path;
    }

    private List<Long> capPathLength(
            List<Long> path, long seedId, Map<Long, Double> nMinus, Map<Long, Double> nPlus
    ) {
        if (path.size() <= MAX_MAIN_PATH_PAPERS) {
            return List.copyOf(path);
        }
        Set<Long> keep = new HashSet<>();
        keep.add(path.get(0));
        keep.add(path.get(path.size() - 1));
        if (path.contains(seedId)) {
            keep.add(seedId);
        }
        List<Long> middle = path.stream()
                .filter(id -> !keep.contains(id))
                .sorted(Comparator.comparingDouble((Long id) -> nMinus.getOrDefault(id, 1.0) * nPlus.getOrDefault(id, 1.0)).reversed())
                .toList();
        for (Long id : middle) {
            if (keep.size() >= MAX_MAIN_PATH_PAPERS) {
                break;
            }
            keep.add(id);
        }
        return path.stream().filter(keep::contains).toList();
    }
}
