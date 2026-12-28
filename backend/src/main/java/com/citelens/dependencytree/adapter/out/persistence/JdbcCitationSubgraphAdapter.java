/*
 * @citelens-id: CL-TRE-AOU-001
 * @citelens-feature: dependencytree
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcRecursiveCteAdapter
 * @citelens-role: PostgreSQL 16 WITH RECURSIVE ... CYCLE + LATERAL + 정밀 절삭 감지 조회 어댑터
 * @citelens-reqs: FR-301, FR-302, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-AOU-001.md
 * @citelens-depends-on: CL-PPR-DOM-004, CL-PPR-DOM-013, CL-PPR-DOM-014, CL-SHR-DOM-001, CL-TRE-DOM-002, CL-TRE-DOM-003, CL-TRE-DOM-006, CL-TRE-DOM-007, CL-TRE-DOM-008, CL-TRE-POU-001
 * @citelens-db-tables: papers, citation_edges
 */
package com.citelens.dependencytree.adapter.out.persistence;

import com.citelens.dependencytree.application.port.out.CitationSubgraphQueryPort;
import com.citelens.dependencytree.domain.CandidateEdge;
import com.citelens.dependencytree.domain.CandidateNode;
import com.citelens.dependencytree.domain.CitationContextSnippet;
import com.citelens.dependencytree.domain.CitationStance;
import com.citelens.dependencytree.domain.TreeDirection;
import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.VenueTier;
import com.citelens.shared.domain.PaperId;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcCitationSubgraphAdapter implements CitationSubgraphQueryPort {
    private static final Logger log = LoggerFactory.getLogger(JdbcCitationSubgraphAdapter.class);
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {};
    private static final String RECURSIVE_SUBGRAPH_SQL = """
            WITH RECURSIVE tree(citing_paper_id, cited_paper_id, depth, is_influential, intent_type, base_edge_score, citation_stance, citation_contexts_json, parent_hub_pruned) AS (
                SELECT e.citing_paper_id, e.cited_paper_id, 1 AS depth, e.is_influential, e.intent_type, e.base_edge_score, e.citation_stance, e.citation_contexts::text, e.parent_hub_pruned
                FROM LATERAL (
                    SELECT raw_e.*, (COUNT(*) OVER () > 25) AS parent_hub_pruned
                    FROM (SELECT citing_paper_id, cited_paper_id, is_influential, intent_type, base_edge_score, citation_stance, citation_contexts
                          FROM citation_edges WHERE citing_paper_id = ? ORDER BY base_edge_score DESC, cited_paper_id ASC LIMIT 26) raw_e
                    ORDER BY raw_e.base_edge_score DESC, raw_e.cited_paper_id ASC LIMIT 25
                ) e
                UNION ALL
                SELECT ne.citing_paper_id, ne.cited_paper_id, t.depth + 1, ne.is_influential, ne.intent_type, ne.base_edge_score, ne.citation_stance, ne.citation_contexts::text, ne.parent_hub_pruned
                FROM tree t CROSS JOIN LATERAL (
                    SELECT raw_n.*, (COUNT(*) OVER () > CASE WHEN t.depth = 1 THEN 6 ELSE 3 END) AS parent_hub_pruned
                    FROM (SELECT citing_paper_id, cited_paper_id, is_influential, intent_type, base_edge_score, citation_stance, citation_contexts
                          FROM citation_edges WHERE citing_paper_id = t.cited_paper_id ORDER BY base_edge_score DESC, cited_paper_id ASC LIMIT CASE WHEN t.depth = 1 THEN 7 ELSE 4 END) raw_n
                    ORDER BY raw_n.base_edge_score DESC, raw_n.cited_paper_id ASC LIMIT CASE WHEN t.depth = 1 THEN 6 ELSE 3 END
                ) ne WHERE t.depth < ?
            ) CYCLE cited_paper_id SET is_cycle USING path
            SELECT citing_paper_id, cited_paper_id, depth, is_influential, intent_type, base_edge_score, citation_stance, citation_contexts_json, parent_hub_pruned
            FROM tree WHERE NOT is_cycle
            """;

    private static final String FORWARD_RECURSIVE_SQL = """
            WITH RECURSIVE tree(citing_paper_id, cited_paper_id, depth, is_influential, intent_type, base_edge_score, citation_stance, citation_contexts_json, parent_hub_pruned) AS (
                SELECT e.citing_paper_id, e.cited_paper_id, 1 AS depth, e.is_influential, e.intent_type, e.base_edge_score, e.citation_stance, e.citation_contexts::text, e.parent_hub_pruned
                FROM LATERAL (
                    SELECT raw_e.*, (COUNT(*) OVER () > 25) AS parent_hub_pruned
                    FROM (SELECT citing_paper_id, cited_paper_id, is_influential, intent_type, base_edge_score, citation_stance, citation_contexts
                          FROM citation_edges WHERE cited_paper_id = ? ORDER BY base_edge_score DESC, citing_paper_id ASC LIMIT 26) raw_e
                    ORDER BY raw_e.base_edge_score DESC, raw_e.citing_paper_id ASC LIMIT 25
                ) e
                UNION ALL
                SELECT ne.citing_paper_id, ne.cited_paper_id, t.depth + 1, ne.is_influential, ne.intent_type, ne.base_edge_score, ne.citation_stance, ne.citation_contexts::text, ne.parent_hub_pruned
                FROM tree t CROSS JOIN LATERAL (
                    SELECT raw_n.*, (COUNT(*) OVER () > CASE WHEN t.depth = 1 THEN 6 ELSE 3 END) AS parent_hub_pruned
                    FROM (SELECT citing_paper_id, cited_paper_id, is_influential, intent_type, base_edge_score, citation_stance, citation_contexts
                          FROM citation_edges WHERE cited_paper_id = t.citing_paper_id ORDER BY base_edge_score DESC, citing_paper_id ASC LIMIT CASE WHEN t.depth = 1 THEN 7 ELSE 4 END) raw_n
                    ORDER BY raw_n.base_edge_score DESC, raw_n.citing_paper_id ASC LIMIT CASE WHEN t.depth = 1 THEN 6 ELSE 3 END
                ) ne WHERE t.depth < ?
            ) CYCLE citing_paper_id SET is_cycle USING path
            SELECT citing_paper_id, cited_paper_id, depth, is_influential, intent_type, base_edge_score, citation_stance, citation_contexts_json, parent_hub_pruned
            FROM tree WHERE NOT is_cycle
            """;

    private static final String FETCH_NODES_SQL = """
            SELECT id, title, published_date, published_year, venue_tier,
                   review_status, document_type, fwci, has_code, influential_citation_count
            FROM papers WHERE id = ANY(?) AND merged_into_id IS NULL
            """;
    private static final String CO_CITATION_SQL = """
            SELECT cited_paper_id, COUNT(DISTINCT citing_paper_id) AS cocite_cnt
            FROM citation_edges WHERE cited_paper_id = ANY(?) AND citing_paper_id = ANY(?)
            GROUP BY cited_paper_id
            """;
    private static final String HAS_MORE_BACKWARD_SQL = "SELECT EXISTS(SELECT 1 FROM citation_edges WHERE citing_paper_id = ANY(?) AND cited_paper_id <> ALL(?) LIMIT 1)";
    private static final String HAS_MORE_FORWARD_SQL = "SELECT EXISTS(SELECT 1 FROM citation_edges WHERE cited_paper_id = ANY(?) AND citing_paper_id <> ALL(?) LIMIT 1)";

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcCitationSubgraphAdapter(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CandidateSubgraph> fetchCandidateSubgraph(PaperId seedPaperId, int hops, TreeDirection direction) {
        TreeDirection dir = direction == null ? TreeDirection.BACKWARD : direction;
        boolean forward = dir == TreeDirection.FORWARD;
        long seedId = seedPaperId.value();
        List<CandidateEdge> edges = new ArrayList<>();
        boolean[] hubPrunedFlag = {false};
        jdbcTemplate.query(forward ? FORWARD_RECURSIVE_SQL : RECURSIVE_SUBGRAPH_SQL, rs -> {
            if (rs.getBoolean("parent_hub_pruned")) hubPrunedFlag[0] = true;
            edges.add(new CandidateEdge(
                    rs.getLong("citing_paper_id"), rs.getLong("cited_paper_id"),
                    rs.getInt("depth"), rs.getBoolean("is_influential"),
                    rs.getString("intent_type"), rs.getDouble("base_edge_score"),
                    CitationStance.fromString(rs.getString("citation_stance")),
                    parseContexts(rs.getString("citation_contexts_json"))
            ));
        }, seedId, hops);

        Map<Long, Integer> minDepth = new HashMap<>();
        minDepth.put(seedId, 0);
        Set<Long> hop1Ids = new HashSet<>();
        Set<Long> maxHopLeaves = new HashSet<>();
        for (CandidateEdge e : edges) {
            long child = forward ? e.citingPaperId() : e.citedPaperId();
            long parent = forward ? e.citedPaperId() : e.citingPaperId();
            minDepth.merge(child, e.depth(), Math::min);
            if (e.depth() == 1 && parent == seedId) hop1Ids.add(child);
            if (e.depth() == hops) maxHopLeaves.add(child);
        }
        Map<Long, CandidateNode> nodes = loadNodes(minDepth);
        CandidateNode seed = nodes.get(seedId);
        if (seed == null) return Optional.empty();
        boolean depthLimitReached = !maxHopLeaves.isEmpty() && hasOutgoingEdges(maxHopLeaves, minDepth.keySet(), forward);
        Map<Long, Integer> coCitations = (forward || hop1Ids.isEmpty()) ? Map.of() : loadCoCitations(nodes.keySet(), hop1Ids);
        return Optional.of(new CandidateSubgraph(seed, nodes, edges, coCitations, hubPrunedFlag[0], depthLimitReached));
    }

    private boolean hasOutgoingEdges(Set<Long> nodeIds, Set<Long> visitedIds, boolean forward) {
        Long[] ids = nodeIds.toArray(Long[]::new);
        Long[] visited = visitedIds.toArray(Long[]::new);
        String sql = forward ? HAS_MORE_FORWARD_SQL : HAS_MORE_BACKWARD_SQL;
        Boolean exists = jdbcTemplate.query(con -> {
            PreparedStatement ps = con.prepareStatement(sql);
            ps.setArray(1, con.createArrayOf("bigint", ids));
            ps.setArray(2, con.createArrayOf("bigint", visited));
            return ps;
        }, rs -> rs.next() && rs.getBoolean(1));
        return Boolean.TRUE.equals(exists);
    }

    private List<String> parseContexts(String json) {
        if (json == null || json.isBlank() || "[]".equals(json.trim())) return List.of();
        try {
            return CitationContextSnippet.truncateSnippets(objectMapper.readValue(json, STRING_LIST_TYPE));
        } catch (Exception ex) {
            log.warn("Failed to parse citation_contexts JSONB: {}", ex.getClass().getSimpleName());
            return List.of();
        }
    }

    private Map<Long, CandidateNode> loadNodes(Map<Long, Integer> minDepth) {
        Long[] ids = minDepth.keySet().toArray(Long[]::new);
        Map<Long, CandidateNode> map = new HashMap<>();
        jdbcTemplate.query(con -> {
            PreparedStatement ps = con.prepareStatement(FETCH_NODES_SQL);
            ps.setArray(1, con.createArrayOf("bigint", ids));
            return ps;
        }, rs -> {
            CandidateNode node = mapNode(rs, minDepth.getOrDefault(rs.getLong("id"), 1));
            map.put(node.paperId(), node);
        });
        return map;
    }

    private Map<Long, Integer> loadCoCitations(Set<Long> targetIds, Set<Long> hop1Ids) {
        Long[] targets = targetIds.toArray(Long[]::new);
        Long[] hop1 = hop1Ids.toArray(Long[]::new);
        Map<Long, Integer> map = new HashMap<>();
        jdbcTemplate.query(con -> {
            PreparedStatement ps = con.prepareStatement(CO_CITATION_SQL);
            ps.setArray(1, con.createArrayOf("bigint", targets));
            ps.setArray(2, con.createArrayOf("bigint", hop1));
            return ps;
        }, rs -> {
            map.put(rs.getLong("cited_paper_id"), rs.getInt("cocite_cnt"));
        });
        return map;
    }

    private CandidateNode mapNode(ResultSet rs, int depth) throws SQLException {
        Date d = rs.getDate("published_date");
        Integer year = rs.getObject("published_year", Integer.class);
        return new CandidateNode(
                rs.getLong("id"), rs.getString("title"), d != null ? d.toLocalDate() : null,
                year != null ? year : 0, VenueTier.valueOf(rs.getString("venue_tier")),
                ReviewStatus.valueOf(rs.getString("review_status")),
                DocumentType.valueOf(rs.getString("document_type")),
                rs.getBigDecimal("fwci"), rs.getBoolean("has_code"),
                rs.getInt("influential_citation_count"), depth
        );
    }
}
