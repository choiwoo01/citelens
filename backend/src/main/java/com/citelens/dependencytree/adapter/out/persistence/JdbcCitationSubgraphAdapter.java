/*
 * @citelens-id: CL-TRE-AOU-001
 * @citelens-feature: dependencytree
 * @citelens-layer: adapter-out
 * @citelens-pattern: JdbcRecursiveCteAdapter
 * @citelens-role: PostgreSQL 16 WITH RECURSIVE ... CYCLE + LATERAL + 역방향 커버링 인덱스 조회 어댑터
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcCitationSubgraphAdapter implements CitationSubgraphQueryPort {
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {};
    private static final String RECURSIVE_SUBGRAPH_SQL = """
            WITH RECURSIVE tree(citing_paper_id, cited_paper_id, depth, is_influential, intent_type, base_edge_score, citation_stance, citation_contexts_json) AS (
                SELECT e.citing_paper_id, e.cited_paper_id, 1 AS depth, e.is_influential, e.intent_type, e.base_edge_score, e.citation_stance, e.citation_contexts::text
                FROM LATERAL (
                    SELECT citing_paper_id, cited_paper_id, is_influential, intent_type, base_edge_score, citation_stance, citation_contexts
                    FROM citation_edges WHERE citing_paper_id = ?
                    ORDER BY base_edge_score DESC, cited_paper_id ASC LIMIT 25
                ) e
                UNION ALL
                SELECT next_e.citing_paper_id, next_e.cited_paper_id, t.depth + 1, next_e.is_influential, next_e.intent_type, next_e.base_edge_score, next_e.citation_stance, next_e.citation_contexts::text
                FROM tree t CROSS JOIN LATERAL (
                    SELECT citing_paper_id, cited_paper_id, is_influential, intent_type, base_edge_score, citation_stance, citation_contexts
                    FROM citation_edges WHERE citing_paper_id = t.cited_paper_id
                    ORDER BY base_edge_score DESC, cited_paper_id ASC LIMIT CASE WHEN t.depth = 1 THEN 6 ELSE 3 END
                ) next_e WHERE t.depth < ?
            ) CYCLE cited_paper_id SET is_cycle USING path
            SELECT citing_paper_id, cited_paper_id, depth, is_influential, intent_type, base_edge_score, citation_stance, citation_contexts_json
            FROM tree WHERE NOT is_cycle
            """;

    private static final String FORWARD_RECURSIVE_SQL = """
            WITH RECURSIVE tree(citing_paper_id, cited_paper_id, depth, is_influential, intent_type, base_edge_score, citation_stance, citation_contexts_json) AS (
                SELECT e.citing_paper_id, e.cited_paper_id, 1 AS depth, e.is_influential, e.intent_type, e.base_edge_score, e.citation_stance, e.citation_contexts::text
                FROM LATERAL (
                    SELECT citing_paper_id, cited_paper_id, is_influential, intent_type, base_edge_score, citation_stance, citation_contexts
                    FROM citation_edges WHERE cited_paper_id = ?
                    ORDER BY base_edge_score DESC, citing_paper_id ASC LIMIT 25
                ) e
                UNION ALL
                SELECT next_e.citing_paper_id, next_e.cited_paper_id, t.depth + 1, next_e.is_influential, next_e.intent_type, next_e.base_edge_score, next_e.citation_stance, next_e.citation_contexts::text
                FROM tree t CROSS JOIN LATERAL (
                    SELECT citing_paper_id, cited_paper_id, is_influential, intent_type, base_edge_score, citation_stance, citation_contexts
                    FROM citation_edges WHERE cited_paper_id = t.citing_paper_id
                    ORDER BY base_edge_score DESC, citing_paper_id ASC LIMIT CASE WHEN t.depth = 1 THEN 6 ELSE 3 END
                ) next_e WHERE t.depth < ?
            ) CYCLE citing_paper_id SET is_cycle USING path
            SELECT citing_paper_id, cited_paper_id, depth, is_influential, intent_type, base_edge_score, citation_stance, citation_contexts_json
            FROM tree WHERE NOT is_cycle
            """;

    private static final String FETCH_NODES_SQL = """
            SELECT id, title, published_date, published_year, venue_tier,
                   review_status, document_type, fwci, has_code, influential_citation_count
            FROM papers
            WHERE id = ANY(?) AND merged_into_id IS NULL
            """;

    private static final String CO_CITATION_SQL = """
            SELECT cited_paper_id, COUNT(DISTINCT citing_paper_id) AS cocite_cnt
            FROM citation_edges
            WHERE cited_paper_id = ANY(?) AND citing_paper_id = ANY(?)
            GROUP BY cited_paper_id
            """;

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcCitationSubgraphAdapter(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<CandidateSubgraph> fetchCandidateSubgraph(PaperId seedPaperId, int hops, TreeDirection direction) {
        TreeDirection dir = direction == null ? TreeDirection.BACKWARD : direction;
        boolean forward = dir == TreeDirection.FORWARD;
        long seedId = seedPaperId.value();
        List<CandidateEdge> edges = jdbcTemplate.query(
                forward ? FORWARD_RECURSIVE_SQL : RECURSIVE_SUBGRAPH_SQL,
                (rs, rn) -> new CandidateEdge(
                        rs.getLong("citing_paper_id"), rs.getLong("cited_paper_id"),
                        rs.getInt("depth"), rs.getBoolean("is_influential"),
                        rs.getString("intent_type"), rs.getDouble("base_edge_score"),
                        CitationStance.fromString(rs.getString("citation_stance")),
                        parseContexts(rs.getString("citation_contexts_json"))
                ),
                seedId, hops
        );

        Map<Long, Integer> minDepth = new HashMap<>();
        Map<String, Integer> fanoutCount = new HashMap<>();
        minDepth.put(seedId, 0);
        Set<Long> hop1Ids = new HashSet<>();
        boolean depthLimitReached = false;
        boolean hubPruned = false;
        for (CandidateEdge e : edges) {
            long child = forward ? e.citingPaperId() : e.citedPaperId();
            long parent = forward ? e.citedPaperId() : e.citingPaperId();
            minDepth.merge(child, e.depth(), Math::min);
            if (e.depth() == 1 && parent == seedId) {
                hop1Ids.add(child);
            }
            if (e.depth() == hops) {
                depthLimitReached = true;
            }
            int fanout = fanoutCount.merge(parent + "@" + e.depth(), 1, Integer::sum);
            int cap = e.depth() == 1 ? 25 : (e.depth() == 2 ? 6 : 3);
            if (fanout >= cap) {
                hubPruned = true;
            }
        }
        Map<Long, CandidateNode> nodes = loadNodes(minDepth);
        CandidateNode seed = nodes.get(seedId);
        if (seed == null) {
            return Optional.empty();
        }
        Map<Long, Integer> coCitations = (forward || hop1Ids.isEmpty())
                ? Map.of()
                : loadCoCitations(nodes.keySet(), hop1Ids);
        return Optional.of(new CandidateSubgraph(seed, nodes, edges, coCitations, hubPruned, depthLimitReached));
    }

    private List<String> parseContexts(String json) {
        if (json == null || json.isBlank() || "[]".equals(json.trim())) {
            return List.of();
        }
        try {
            return CitationContextSnippet.truncateSnippets(objectMapper.readValue(json, STRING_LIST_TYPE));
        } catch (Exception ex) {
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
        return new CandidateNode(
                rs.getLong("id"), rs.getString("title"), d != null ? d.toLocalDate() : null,
                rs.getInt("published_year"), VenueTier.valueOf(rs.getString("venue_tier")),
                ReviewStatus.valueOf(rs.getString("review_status")),
                DocumentType.valueOf(rs.getString("document_type")),
                rs.getBigDecimal("fwci"), rs.getBoolean("has_code"),
                rs.getInt("influential_citation_count"), depth
        );
    }
}
