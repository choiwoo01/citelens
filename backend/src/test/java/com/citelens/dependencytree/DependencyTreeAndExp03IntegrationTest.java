package com.citelens.dependencytree;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.citelens.support.AbstractIntegrationTest;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class DependencyTreeAndExp03IntegrationTest extends AbstractIntegrationTest {

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;
    private long seedId;
    private long rootCoreId;

    @Autowired
    DependencyTreeAndExp03IntegrationTest(
            MockMvc mockMvc, JdbcTemplate jdbcTemplate, StringRedisTemplate redisTemplate
    ) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
        this.redisTemplate = redisTemplate;
    }

    @BeforeEach
    void seedHubGraph() {
        jdbcTemplate.execute("TRUNCATE TABLE outbox_events, analysis_jobs, paper_lenses, citation_edges, paper_external_ids, papers RESTART IDENTITY CASCADE");
        seedId = insertPaper("Seed Hub Paper", 2025, "TOP_CONF", "VERIFIED_HIGH", 50);
        long bridgePreprint = insertPaper("Bridge Preprint", 2023, "PREPRINT_ONLY", "PREPRINT", 120);
        long h1Verified = insertPaper("Strong Hop1 Ref", 2023, "TOP_CONF", "VERIFIED_HIGH", 300);
        long retractedAnc = insertPaper("Retracted Foundation", 2020, "TOP_JOURNAL", "RETRACTED", 400);
        long concernAnc = insertPaper("Concerned Study", 2021, "OTHER_VENUE", "CONCERN_FLAGGED", 220);
        long rootCore = insertPaper("Co-cited Root", 2017, "TOP_CONF", "VERIFIED_HIGH", 15000);
        rootCoreId = rootCore;

        // Seed cites high-scoring bridge + verified hop1 + mutual cycle
        insertEdge(seedId, bridgePreprint, true, "METHODOLOGY", 0.98f);
        jdbcTemplate.update(
                "UPDATE citation_edges SET citation_stance = 'CONTRASTING', citation_contexts = CAST(? AS jsonb) WHERE citing_paper_id = ? AND cited_paper_id = ?",
                "[\"Unlike the bridge baseline, our method reduces latency.\"]", seedId, bridgePreprint
        );
        insertEdge(seedId, h1Verified, true, "RESULT", 0.97f);
        insertEdge(bridgePreprint, seedId, false, "BACKGROUND", 0.99f); // cycle edge
        insertEdge(bridgePreprint, retractedAnc, true, "METHODOLOGY", 0.96f);
        insertEdge(h1Verified, concernAnc, true, "RESULT", 0.95f);
        insertEdge(retractedAnc, rootCore, true, "METHODOLOGY", 0.94f);
        insertEdge(concernAnc, rootCore, true, "METHODOLOGY", 0.93f);

        // Hub fan-out: 118 extra hop-1 references (total 120 hop-1 refs)
        for (int i = 0; i < 118; i++) {
            long refId = insertPaper("Hop1 Ref " + i, 2022, "OTHER_VENUE", "PEER_REVIEWED", i + 10);
            insertEdge(seedId, refId, false, "BACKGROUND", 0.1f + (i % 5) * 0.05f);
            if (i < 10) {
                insertEdge(refId, rootCore, false, "BACKGROUND", 0.5f);
            }
        }
        jdbcTemplate.execute("ANALYZE papers, citation_edges");
        redisTemplate.delete("citelens:tree:v3:" + seedId + ":BACKWARD:3:30");
        redisTemplate.delete("citelens:tree:v3:" + rootCoreId + ":FORWARD:3:30");
    }

    @Test
    void returnsForwardFollowUpCitationsFromRootCoreAndCachesInRedis() throws Exception {
        String body = mockMvc.perform(get("/api/v1/papers/" + rootCoreId + "/dependency-tree")
                        .param("hops", "3").param("maxNodes", "30").param("direction", "FORWARD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seedPaperId").value(rootCoreId))
                .andExpect(jsonPath("$.meta.direction").value("FORWARD"))
                .andExpect(jsonPath("$.meta.cacheHit").value(false))
                .andExpect(jsonPath("$.meta.truncationReasons").isArray())
                .andExpect(jsonPath("$.meta.mainPathPaperIds").isArray())
                .andExpect(jsonPath("$.meta.mainPathPaperIds.length()").value(org.hamcrest.Matchers.lessThanOrEqualTo(5)))
                .andExpect(jsonPath("$.nodes[0].paperId").value(rootCoreId))
                .andExpect(jsonPath("$.nodes[0].readingOrderRank").value(1))
                .andExpect(jsonPath("$.meta.totalNodes").value(org.hamcrest.Matchers.greaterThanOrEqualTo(4)))
                .andReturn().getResponse().getContentAsString();
        assertMainPathContiguous(body);

        mockMvc.perform(get("/api/v1/papers/" + rootCoreId + "/dependency-tree")
                        .param("hops", "0").param("maxNodes", "30"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
        mockMvc.perform(get("/api/v1/papers/" + rootCoreId + "/dependency-tree")
                        .param("hops", "3").param("maxNodes", "3"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));

        mockMvc.perform(get("/api/v1/papers/" + rootCoreId + "/dependency-tree")
                        .param("hops", "3").param("maxNodes", "30").param("direction", "FORWARD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.direction").value("FORWARD"))
                .andExpect(jsonPath("$.meta.cacheHit").value(true));

        List<String> plan = jdbcTemplate.queryForList("""
                EXPLAIN (ANALYZE, BUFFERS)
                WITH RECURSIVE tree(citing_paper_id, cited_paper_id, depth, base_edge_score) AS (
                    SELECT e.citing_paper_id, e.cited_paper_id, 1, e.base_edge_score
                    FROM LATERAL (
                        SELECT citing_paper_id, cited_paper_id, base_edge_score
                        FROM citation_edges WHERE cited_paper_id = ?
                        ORDER BY base_edge_score DESC, citing_paper_id ASC LIMIT 25
                    ) e
                    UNION ALL
                    SELECT next_e.citing_paper_id, next_e.cited_paper_id, t.depth + 1, next_e.base_edge_score
                    FROM tree t
                    CROSS JOIN LATERAL (
                        SELECT citing_paper_id, cited_paper_id, base_edge_score
                        FROM citation_edges WHERE cited_paper_id = t.citing_paper_id
                        ORDER BY base_edge_score DESC, citing_paper_id ASC
                        LIMIT CASE WHEN t.depth = 1 THEN 6 ELSE 3 END
                    ) next_e
                    WHERE t.depth < 3
                ) CYCLE citing_paper_id SET is_cycle USING path
                SELECT citing_paper_id, cited_paper_id, depth, base_edge_score
                FROM tree WHERE NOT is_cycle
                """, String.class, rootCoreId);
        assertThat(plan).isNotEmpty();
        System.out.println("[EXP-03 FORWARD EXPLAIN]\n" + String.join("\n", plan));
    }

    @Test
    void returnsPrunedDagWithIntegrityCountsAndCachesInRedis() throws Exception {
        String missBody = mockMvc.perform(get("/api/v1/papers/" + seedId + "/dependency-tree")
                        .param("hops", "3").param("maxNodes", "30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seedPaperId").value(seedId))
                .andExpect(jsonPath("$.meta.cacheHit").value(false))
                .andExpect(jsonPath("$.meta.cycleRemovedCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.meta.retractedAncestorCount").value(1))
                .andExpect(jsonPath("$.meta.concernAncestorCount").value(1))
                .andExpect(jsonPath("$.meta.preprintAncestorCount").value(1))
                .andExpect(jsonPath("$.meta.totalNodes").value(org.hamcrest.Matchers.lessThanOrEqualTo(30)))
                .andExpect(jsonPath("$.meta.truncationReasons").isArray())
                .andExpect(jsonPath("$.meta.truncationReasons", org.hamcrest.Matchers.hasItem("HUB_PRUNED")))
                .andExpect(jsonPath("$.meta.mainPathPaperIds").isArray())
                .andExpect(jsonPath("$.meta.mainPathPaperIds.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.edges[?(@.citationStance == 'CONTRASTING')].citationContexts",
                        org.hamcrest.Matchers.contains(
                                org.hamcrest.Matchers.contains("Unlike the bridge baseline, our method reduces latency.")
                        )))
                .andReturn().getResponse().getContentAsString();

        long hitStart = System.nanoTime();
        mockMvc.perform(get("/api/v1/papers/" + seedId + "/dependency-tree")
                        .param("hops", "3").param("maxNodes", "30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.cacheHit").value(true));
        double hitMs = (System.nanoTime() - hitStart) / 1_000_000.0;

        // 404 for missing seed
        mockMvc.perform(get("/api/v1/papers/999999/dependency-tree"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PAPER_NOT_FOUND"));

        int payloadBytes = missBody.getBytes(StandardCharsets.UTF_8).length;
        assertThat(payloadBytes).isLessThan(65_536);
        assertMainPathContiguous(missBody);
        System.out.printf("[EXP-03 CACHE] redis_hit_ms=%.2f | payload_kb=%.2f%n", hitMs, payloadBytes / 1024.0);
    }

    @Test
    void exactTwentyFiveReferencesDoesNotFlagHubPruned() throws Exception {
        long exactHub = insertPaper("Exact 25 Ref Paper", 2025, "TOP_CONF", "VERIFIED_HIGH", 10);
        for (int i = 0; i < 25; i++) {
            long ref = insertPaper("Exact Ref " + i, 2022, "OTHER_VENUE", "PEER_REVIEWED", 5);
            insertEdge(exactHub, ref, false, "BACKGROUND", 0.5f);
        }
        mockMvc.perform(get("/api/v1/papers/" + exactHub + "/dependency-tree")
                        .param("hops", "1").param("maxNodes", "30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.truncationReasons", org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem("HUB_PRUNED"))));
    }

    private void assertMainPathContiguous(String responseJson) throws Exception {
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        var root = mapper.readTree(responseJson);
        var mp = root.path("meta").path("mainPathPaperIds");
        Set<String> edgeKeys = new HashSet<>();
        for (var e : root.path("edges")) {
            edgeKeys.add(e.path("citedPaperId").asLong() + "->" + e.path("citingPaperId").asLong());
        }
        assertThat(mp.size()).isLessThanOrEqualTo(5);
        for (int i = 0; i + 1 < mp.size(); i++) {
            assertThat(edgeKeys).contains(mp.get(i).asLong() + "->" + mp.get(i + 1).asLong());
        }
    }

    @Test
    void exp03LogsAppNPlus1BfsVsRecursiveCteLateralExplain() {
        // Before: naive app-level N+1 BFS (1 SQL query per visited node)
        long bfsStart = System.nanoTime();
        int bfsQueries = 0;
        Set<Long> visited = new HashSet<>();
        Queue<long[]> q = new ArrayDeque<>();
        q.add(new long[]{seedId, 0});
        visited.add(seedId);
        while (!q.isEmpty()) {
            long[] cur = q.poll();
            if (cur[1] >= 3) {
                continue;
            }
            bfsQueries++;
            List<Long> cited = jdbcTemplate.queryForList(
                    "SELECT cited_paper_id FROM citation_edges WHERE citing_paper_id = ?",
                    Long.class, cur[0]);
            for (Long next : cited) {
                if (visited.add(next)) {
                    q.add(new long[]{next, cur[1] + 1});
                }
            }
        }
        double bfsMs = (System.nanoTime() - bfsStart) / 1_000_000.0;

        // After: single WITH RECURSIVE ... CYCLE + CROSS JOIN LATERAL
        long cteStart = System.nanoTime();
        List<String> plan = jdbcTemplate.queryForList("""
                EXPLAIN (ANALYZE, BUFFERS)
                WITH RECURSIVE tree(citing_paper_id, cited_paper_id, depth, base_edge_score) AS (
                    SELECT e.citing_paper_id, e.cited_paper_id, 1, e.base_edge_score
                    FROM LATERAL (
                        SELECT citing_paper_id, cited_paper_id, base_edge_score
                        FROM citation_edges WHERE citing_paper_id = ?
                        ORDER BY base_edge_score DESC, cited_paper_id ASC LIMIT 25
                    ) e
                    UNION ALL
                    SELECT next_e.citing_paper_id, next_e.cited_paper_id, t.depth + 1, next_e.base_edge_score
                    FROM tree t
                    CROSS JOIN LATERAL (
                        SELECT citing_paper_id, cited_paper_id, base_edge_score
                        FROM citation_edges WHERE citing_paper_id = t.cited_paper_id
                        ORDER BY base_edge_score DESC, cited_paper_id ASC
                        LIMIT CASE WHEN t.depth = 1 THEN 6 ELSE 3 END
                    ) next_e
                    WHERE t.depth < 3
                ) CYCLE cited_paper_id SET is_cycle USING path
                SELECT citing_paper_id, cited_paper_id, depth, base_edge_score
                FROM tree WHERE NOT is_cycle
                """, String.class, seedId);
        double cteMs = (System.nanoTime() - cteStart) / 1_000_000.0;

        assertThat(bfsQueries).isGreaterThan(50);
        assertThat(plan).isNotEmpty();
        System.out.printf("[EXP-03 SQL] n_plus_1_queries=%d (%.2fms) | cte_lateral_queries=1 (%.2fms)%n",
                bfsQueries, bfsMs, cteMs);
        System.out.println("[EXP-03 EXPLAIN]\n" + String.join("\n", plan));
    }

    private long insertPaper(String title, int year, String tier, String reviewStatus, int infCit) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO papers (title, published_date, published_year, venue_tier, review_status, influential_citation_count)
                VALUES (?, make_date(?, 6, 1), ?, ?, ?, ?) RETURNING id
                """, Long.class, title, year, year, tier, reviewStatus, infCit);
    }

    private void insertEdge(long citing, long cited, boolean influential, String intent, float score) {
        jdbcTemplate.update("""
                INSERT INTO citation_edges (citing_paper_id, cited_paper_id, is_influential, intent_type, base_edge_score)
                VALUES (?, ?, ?, ?, ?) ON CONFLICT DO NOTHING
                """, citing, cited, influential, intent, score);
    }
}
