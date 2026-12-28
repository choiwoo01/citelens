/*
 * @citelens-id: CL-TRE-DOM-005
 * @citelens-feature: dependencytree
 * @citelens-layer: domain
 * @citelens-pattern: DomainPolicy
 * @citelens-role: 시드 맥락 재가중치·전순서 사이클 제거·연결성 보장 가지치기·오염 집계기
 * @citelens-reqs: FR-301, FR-302, NFR-02, NFR-04
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-DOM-005.md
 * @citelens-depends-on: CL-PPR-DOM-014, CL-TRE-DOM-001, CL-TRE-DOM-002, CL-TRE-DOM-003, CL-TRE-DOM-004, CL-TRE-DOM-006, CL-TRE-DOM-009
 */
package com.citelens.dependencytree.domain;

import com.citelens.paper.domain.ReviewStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

public final class DependencyTreePruner {
    private static final double CROSS_LINK_MIN_WEIGHT = 0.45;
    private static final Comparator<CandidateNode> TOTAL_ORDER = Comparator
            .comparing((CandidateNode n) -> n.publishedDate() != null ? n.publishedDate() : LocalDate.of(9999, 12, 31))
            .thenComparing(Comparator.comparingInt(CandidateNode::influentialCitations).reversed())
            .thenComparingLong(CandidateNode::paperId);

    public DependencyTreeGraph prune(
            CandidateNode seed, Map<Long, CandidateNode> candidates, List<CandidateEdge> rawEdges,
            Map<Long, Integer> coCitationCounts, int requestedHops, int maxNodes
    ) {
        return prune(seed, candidates, rawEdges, coCitationCounts, requestedHops, maxNodes, TreeDirection.BACKWARD, false, false);
    }

    public DependencyTreeGraph prune(
            CandidateNode seed, Map<Long, CandidateNode> candidates, List<CandidateEdge> rawEdges,
            Map<Long, Integer> coCitationCounts, int requestedHops, int maxNodes, TreeDirection direction
    ) {
        return prune(seed, candidates, rawEdges, coCitationCounts, requestedHops, maxNodes, direction, false, false);
    }

    public DependencyTreeGraph prune(
            CandidateNode seed, Map<Long, CandidateNode> candidates, List<CandidateEdge> rawEdges,
            Map<Long, Integer> coCitationCounts, int requestedHops, int maxNodes,
            TreeDirection direction, boolean hubPruned, boolean depthLimitReached
    ) {
        TreeDirection dir = direction == null ? TreeDirection.BACKWARD : direction;
        Map<Long, CandidateNode> allNodes = new HashMap<>(candidates);
        allNodes.put(seed.paperId(), seed);
        Map<Long, Integer> orderRank = buildTotalOrderRank(allNodes);

        List<CandidateEdge> dagEdges = new ArrayList<>();
        int cyclesRemoved = 0;
        for (CandidateEdge e : dedupeEdges(rawEdges)) {
            if (!allNodes.containsKey(e.citingPaperId()) || !allNodes.containsKey(e.citedPaperId())) continue;
            if (e.citingPaperId() == e.citedPaperId() || orderRank.get(e.citedPaperId()) >= orderRank.get(e.citingPaperId())) {
                cyclesRemoved++;
                continue;
            }
            dagEdges.add(e);
        }

        int hop1Count = Math.max(1, (int) dagEdges.stream()
                .filter(e -> parentId(e, dir) == seed.paperId()).count());
        int maxInfCit = Math.max(1, allNodes.values().stream().mapToInt(CandidateNode::influentialCitations).max().orElse(1));
        List<ScoredEdge> scored = scoreEdges(dagEdges, allNodes, coCitationCounts, hop1Count, maxInfCit, dir);

        SelectionResult selection = selectReachableTopNodes(seed.paperId(), scored, allNodes, maxNodes, dir);
        List<DependencyTreeGraph.TreeEdge> treeEdges = classifyEdges(selection.keptIds(), scored, dir);
        List<DependencyTreeGraph.TreeNode> treeNodes = buildRankedNodes(seed.paperId(), selection.keptIds(), allNodes, orderRank, dir);

        int retracted = 0, concern = 0, preprint = 0;
        for (DependencyTreeGraph.TreeNode n : treeNodes) {
            if (n.paperId() == seed.paperId()) continue;
            if (n.reviewStatus() == ReviewStatus.RETRACTED) retracted++;
            else if (n.reviewStatus() == ReviewStatus.CONCERN_FLAGGED) concern++;
            else if (n.reviewStatus() == ReviewStatus.PREPRINT) preprint++;
        }
        List<String> reasons = buildReasons(hubPruned, selection.maxNodesCapped(), cyclesRemoved > 0, depthLimitReached);
        var meta = new DependencyTreeGraph.TreeMeta(
                requestedHops, maxNodes, treeNodes.size(), cyclesRemoved,
                retracted, concern, preprint, hubPruned || selection.maxNodesCapped(), false, dir, reasons, List.of()
        );
        return new DependencyTreeGraph(seed.paperId(), meta, treeNodes, treeEdges);
    }

    private SelectionResult selectReachableTopNodes(
            long seedId, List<ScoredEdge> edges, Map<Long, CandidateNode> allNodes, int maxNodes, TreeDirection dir
    ) {
        Map<Long, List<Long>> adj = new HashMap<>();
        for (ScoredEdge se : edges) {
            adj.computeIfAbsent(parentId(se.edge(), dir), k -> new ArrayList<>()).add(childId(se.edge(), dir));
        }
        Set<Long> reachable = bfsReachable(seedId, adj, null);
        Map<Long, Double> bestNodeScore = new HashMap<>();
        bestNodeScore.put(seedId, Double.MAX_VALUE);
        for (ScoredEdge se : edges) {
            long child = childId(se.edge(), dir);
            if (!reachable.contains(child)) continue;
            double depthPenalty = Math.pow(0.85, Math.max(0, se.edge().depth() - 1));
            bestNodeScore.merge(child, se.weight() * depthPenalty, Math::max);
        }
        boolean maxNodesCapped = bestNodeScore.size() > maxNodes;
        Set<Long> chosen = new HashSet<>(bestNodeScore.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed()
                        .thenComparing(e -> allNodes.get(e.getKey()).paperId()))
                .limit(Math.max(1, maxNodes))
                .map(Map.Entry::getKey)
                .toList());
        Set<Long> connected = bfsReachable(seedId, adj, chosen);
        return new SelectionResult(connected, maxNodesCapped);
    }

    private Set<Long> bfsReachable(long seedId, Map<Long, List<Long>> adj, Set<Long> allowed) {
        Set<Long> visited = new HashSet<>();
        Queue<Long> queue = new ArrayDeque<>();
        visited.add(seedId);
        queue.add(seedId);
        while (!queue.isEmpty()) {
            long cur = queue.poll();
            for (long next : adj.getOrDefault(cur, List.of())) {
                if ((allowed == null || allowed.contains(next)) && visited.add(next)) {
                    queue.add(next);
                }
            }
        }
        return visited;
    }

    private List<String> buildReasons(boolean hubPruned, boolean maxNodesCap, boolean cycleRemoved, boolean depthLimit) {
        List<String> out = new ArrayList<>();
        if (hubPruned) out.add(GraphTruncationReason.HUB_PRUNED.name());
        if (maxNodesCap) out.add(GraphTruncationReason.MAX_NODES_CAP.name());
        if (cycleRemoved) out.add(GraphTruncationReason.CYCLE_REMOVED.name());
        if (depthLimit) out.add(GraphTruncationReason.DEPTH_LIMIT.name());
        if (out.isEmpty()) out.add(GraphTruncationReason.COMPLETE.name());
        return out;
    }

    private Map<Long, Integer> buildTotalOrderRank(Map<Long, CandidateNode> allNodes) {
        List<CandidateNode> sorted = new ArrayList<>(allNodes.values());
        sorted.sort(TOTAL_ORDER);
        Map<Long, Integer> rank = new HashMap<>();
        for (int i = 0; i < sorted.size(); i++) rank.put(sorted.get(i).paperId(), i);
        return rank;
    }

    private List<CandidateEdge> dedupeEdges(List<CandidateEdge> rawEdges) {
        Map<String, CandidateEdge> unique = new HashMap<>();
        for (CandidateEdge e : rawEdges) {
            unique.merge(e.citingPaperId() + "->" + e.citedPaperId(), e, (a, b) -> a.baseEdgeScore() >= b.baseEdgeScore() ? a : b);
        }
        return new ArrayList<>(unique.values());
    }

    private List<ScoredEdge> scoreEdges(
            List<CandidateEdge> edges, Map<Long, CandidateNode> nodes,
            Map<Long, Integer> coCitations, int hop1Count, int maxInfCit, TreeDirection dir
    ) {
        double logMax = Math.log1p(maxInfCit);
        List<ScoredEdge> out = new ArrayList<>(edges.size());
        for (CandidateEdge e : edges) {
            long target = childId(e, dir);
            double iInf = e.isInfluential() ? 1.0 : 0.2;
            double sIntent = switch (e.intentType() == null ? "" : e.intentType()) {
                case "METHODOLOGY" -> 1.0;
                case "RESULT" -> 0.7;
                default -> 0.3;
            };
            double coCite = Math.min(1.0, coCitations.getOrDefault(target, 0) / (double) hop1Count);
            double normCit = logMax > 0 ? Math.log1p(nodes.get(target).influentialCitations()) / logMax : 0.0;
            double w = round3(0.35 * iInf + 0.25 * sIntent + 0.25 * coCite + 0.15 * normCit);
            String reason = "METHODOLOGY".equals(e.intentType()) ? "METHOD_EXTENSION"
                    : ("RESULT".equals(e.intentType()) ? "RESULT_BASELINE" : (coCite >= 0.25 ? "CO_CITED_CORE" : "FOUNDATIONAL_REF"));
            out.add(new ScoredEdge(e, w, reason));
        }
        return out;
    }

    private List<DependencyTreeGraph.TreeEdge> classifyEdges(
            Set<Long> keptIds, List<ScoredEdge> edges, TreeDirection dir
    ) {
        Map<Long, List<ScoredEdge>> byTarget = new HashMap<>();
        for (ScoredEdge se : edges) {
            if (keptIds.contains(se.edge().citingPaperId()) && keptIds.contains(se.edge().citedPaperId())) {
                byTarget.computeIfAbsent(childId(se.edge(), dir), k -> new ArrayList<>()).add(se);
            }
        }
        List<DependencyTreeGraph.TreeEdge> out = new ArrayList<>();
        for (List<ScoredEdge> incoming : byTarget.values()) {
            incoming.sort(Comparator.comparingDouble(ScoredEdge::weight).reversed());
            for (int i = 0; i < incoming.size(); i++) {
                ScoredEdge se = incoming.get(i);
                if (i == 0 || se.weight() >= CROSS_LINK_MIN_WEIGHT) {
                    out.add(new DependencyTreeGraph.TreeEdge(
                            se.edge().citingPaperId(), se.edge().citedPaperId(),
                            i == 0 ? TreeEdgeRole.PRIMARY : TreeEdgeRole.CROSS_LINK,
                            se.weight(), se.reason(), se.edge().isInfluential(),
                            se.edge().citationStance(), se.edge().citationContexts()
                    ));
                }
            }
        }
        return out;
    }

    private List<DependencyTreeGraph.TreeNode> buildRankedNodes(
            long seedId, Set<Long> keptIds, Map<Long, CandidateNode> allNodes,
            Map<Long, Integer> orderRank, TreeDirection dir
    ) {
        int seedRank = dir == TreeDirection.FORWARD ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        List<CandidateNode> kept = keptIds.stream().map(allNodes::get)
                .sorted(Comparator.comparingInt(n -> n.paperId() == seedId ? seedRank : orderRank.get(n.paperId())))
                .toList();
        List<DependencyTreeGraph.TreeNode> out = new ArrayList<>(kept.size());
        for (int i = 0; i < kept.size(); i++) {
            CandidateNode n = kept.get(i);
            out.add(new DependencyTreeGraph.TreeNode(
                    n.paperId(), n.title(), n.publishedYear(), n.venueTier(), n.reviewStatus(), n.documentType(),
                    n.fwci(), n.paperId() == seedId ? 0 : n.depth(), i + 1, n.hasCode(), n.influentialCitations()
            ));
        }
        return out;
    }

    private long parentId(CandidateEdge edge, TreeDirection dir) {
        return dir == TreeDirection.FORWARD ? edge.citedPaperId() : edge.citingPaperId();
    }

    private long childId(CandidateEdge edge, TreeDirection dir) {
        return dir == TreeDirection.FORWARD ? edge.citingPaperId() : edge.citedPaperId();
    }

    private double round3(double v) {
        return BigDecimal.valueOf(Math.max(0.0, Math.min(1.0, v))).setScale(3, RoundingMode.HALF_UP).doubleValue();
    }

    private record ScoredEdge(CandidateEdge edge, double weight, String reason) {}
    private record SelectionResult(Set<Long> keptIds, boolean maxNodesCapped) {}
}
