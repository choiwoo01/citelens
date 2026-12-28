package com.citelens.migration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.citelens.support.AbstractIntegrationTest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;

class FlywayMigrationIntegrationTest extends AbstractIntegrationTest {

    private final JdbcClient jdbcClient;
    private final StringRedisTemplate redisTemplate;

    @Autowired
    FlywayMigrationIntegrationTest(JdbcClient jdbcClient, StringRedisTemplate redisTemplate) {
        this.jdbcClient = jdbcClient;
        this.redisTemplate = redisTemplate;
    }

    @Test
    void appliesAllMigrationsThroughV10AndUpgradesPgVector() {
        Integer pgTrgm = jdbcClient.sql("SELECT COUNT(*) FROM pg_extension WHERE extname = 'pg_trgm'")
                .query(Integer.class)
                .single();
        assertThat(pgTrgm).isEqualTo(1);
        String pgVectorVersion = jdbcClient.sql("SELECT extversion FROM pg_extension WHERE extname = 'vector'")
                .query(String.class)
                .single();
        assertThat(pgVectorVersion).isNotNull();
        String[] parts = pgVectorVersion.split("\\.");
        int major = Integer.parseInt(parts[0]);
        int minor = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
        int patch = parts.length > 2 ? Integer.parseInt(parts[2]) : 0;
        boolean atLeast084 = major > 0 || minor > 8 || (minor == 8 && patch >= 4);
        assertThat(atLeast084).as("pgvector version must be >= 0.8.4, got %s", pgVectorVersion).isTrue();

        List<String> tables = jdbcClient.sql(
                        "SELECT tablename FROM pg_tables WHERE schemaname = 'public' ORDER BY tablename")
                .query(String.class)
                .list();
        assertThat(tables).contains(
                "papers",
                "paper_external_ids",
                "citation_edges",
                "paper_lenses",
                "analysis_jobs",
                "outbox_events",
                "authors",
                "paper_authors",
                "paper_id_redirects",
                "ingestion_sync_watermarks",
                "lens_comparisons",
                "author_trajectories"
        );

        List<String> columns = jdbcClient.sql(
                        "SELECT column_name FROM information_schema.columns WHERE table_name = 'papers'")
                .query(String.class)
                .list();
        assertThat(columns).contains(
                "domain_profile",
                "primary_field",
                "primary_subfield",
                "topics",
                "document_type",
                "review_status",
                "retraction_reason",
                "retraction_notice_doi",
                "fwci",
                "cited_by_percentile",
                "trust_signals",
                "embedding",
                "embedding_model",
                "openalex_updated_date",
                "metrics_synced_at"
        );

        List<String> indexes = jdbcClient.sql(
                        "SELECT indexname FROM pg_indexes WHERE schemaname = 'public' ORDER BY indexname")
                .query(String.class)
                .list();
        assertThat(indexes).contains(
                "idx_papers_search_vector",
                "idx_papers_title_trgm",
                "idx_papers_categories",
                "idx_papers_active_tier_year_accel",
                "idx_papers_active_has_code",
                "idx_papers_topics",
                "idx_papers_peer_reviewed_profile_fwci",
                "idx_papers_peer_reviewed_tier_accel",
                "idx_papers_peer_reviewed_fts",
                "idx_papers_peer_reviewed_halfvec_hnsw",
                "idx_papers_integrity_alerts",
                "idx_citation_edges_forward_top_m",
                "idx_citation_edges_reverse_covering",
                "idx_citation_edges_reverse_top_m",
                "uq_mv_paper_facet_stats",
                "uq_mv_citation_hub_stats",
                "idx_paper_lenses_upgrade_pending",
                "idx_analysis_jobs_processing_lease",
                "idx_outbox_events_ready",
                "idx_citation_edges_s2_pending",
                "idx_paper_external_ids_doi_lower",
                "idx_paper_authors_author_id",
                "idx_paper_id_redirects_canonical",
                "idx_lens_comparisons_created",
                "idx_author_trajectories_author"
        );

        List<String> edgeCols = jdbcClient.sql(
                        "SELECT column_name FROM information_schema.columns WHERE table_name = 'citation_edges'")
                .query(String.class)
                .list();
        assertThat(edgeCols).contains("citation_contexts", "citation_stance", "s2_enriched_at");

        List<String> edgeConstraints = jdbcClient.sql(
                        "SELECT conname FROM pg_constraint WHERE conrelid = 'citation_edges'::regclass")
                .query(String.class)
                .list();
        assertThat(edgeConstraints).contains("chk_citation_edges_contexts_cap", "chk_citation_edges_stance");

        Integer invalidIndexes = jdbcClient.sql("SELECT COUNT(*) FROM pg_index WHERE NOT indisvalid")
                .query(Integer.class)
                .single();
        assertThat(invalidIndexes).isZero();

        List<String> matviews = jdbcClient.sql(
                        "SELECT matviewname FROM pg_matviews WHERE schemaname = 'public' ORDER BY matviewname")
                .query(String.class)
                .list();
        assertThat(matviews).contains("mv_paper_facet_stats", "mv_citation_hub_stats");
    }

    @Test
    void enforcesV9CitationEdgeCheckConstraintsOnInvalidRows() {
        jdbcClient.sql("TRUNCATE TABLE citation_edges, papers RESTART IDENTITY CASCADE").update();
        long p1 = jdbcClient.sql("INSERT INTO papers (title, published_year, venue_tier, review_status) VALUES ('P1', 2024, 'TOP_CONF', 'VERIFIED_HIGH') RETURNING id")
                .query(Long.class).single();
        long p2 = jdbcClient.sql("INSERT INTO papers (title, published_year, venue_tier, review_status) VALUES ('P2', 2023, 'TOP_CONF', 'VERIFIED_HIGH') RETURNING id")
                .query(Long.class).single();

        assertThatThrownBy(() -> jdbcClient.sql(
                "INSERT INTO citation_edges (citing_paper_id, cited_paper_id, citation_contexts) VALUES (?, ?, '{\"not\":\"array\"}'::jsonb)")
                .params(p1, p2).update()).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbcClient.sql(
                "INSERT INTO citation_edges (citing_paper_id, cited_paper_id, citation_contexts) VALUES (?, ?, '[\"a\",\"b\",\"c\"]'::jsonb)")
                .params(p1, p2).update()).isInstanceOf(DataIntegrityViolationException.class);
        String over1200 = "[\"" + "a".repeat(1205) + "\"]";
        assertThatThrownBy(() -> jdbcClient.sql(
                "INSERT INTO citation_edges (citing_paper_id, cited_paper_id, citation_contexts) VALUES (?, ?, CAST(? AS jsonb))")
                .params(p1, p2, over1200).update()).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbcClient.sql(
                "INSERT INTO citation_edges (citing_paper_id, cited_paper_id, citation_stance) VALUES (?, ?, 'INVALID_STANCE')")
                .params(p1, p2).update()).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void enforcesV10DiffLensAndAuthorTrajectoryCheckConstraints() {
        jdbcClient.sql("TRUNCATE TABLE lens_comparisons, author_trajectories, authors RESTART IDENTITY CASCADE").update();
        jdbcClient.sql("INSERT INTO authors (openalex_author_id, display_name) VALUES ('A1', 'Constraint Author')").update();
        String goodHash = "a".repeat(64);
        assertThatThrownBy(() -> jdbcClient.sql(
                "INSERT INTO lens_comparisons (comparison_hash, paper_ids, prompt_version, synthesis_json, model_name) VALUES ('NOT_HEX', ARRAY[1,2]::bigint[], 'diff-lens-v1.0', '{}'::jsonb, 'm')")
                .update()).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbcClient.sql(
                "INSERT INTO lens_comparisons (comparison_hash, paper_ids, prompt_version, synthesis_json, model_name) VALUES (?, ARRAY[1,2]::bigint[], 'diff-lens-v1.0', '{}'::jsonb, 'm')")
                .param("A".repeat(64)).update()).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbcClient.sql(
                "INSERT INTO lens_comparisons (comparison_hash, paper_ids, prompt_version, synthesis_json, model_name) VALUES (?, ARRAY[1]::bigint[], 'diff-lens-v1.0', '{}'::jsonb, 'm')")
                .param(goodHash).update()).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbcClient.sql(
                "INSERT INTO lens_comparisons (comparison_hash, paper_ids, prompt_version, synthesis_json, model_name) VALUES (?, ARRAY[1,2,3,4,5,6]::bigint[], 'diff-lens-v1.0', '{}'::jsonb, 'm')")
                .param(goodHash).update()).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbcClient.sql(
                "INSERT INTO lens_comparisons (comparison_hash, paper_ids, prompt_version, synthesis_json, model_name) VALUES (?, ARRAY[1,NULL]::bigint[], 'diff-lens-v1.0', '{}'::jsonb, 'm')")
                .param(goodHash).update()).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbcClient.sql(
                "INSERT INTO lens_comparisons (comparison_hash, paper_ids, prompt_version, synthesis_json, model_name) VALUES (?, ARRAY[1,2]::bigint[], 'diff-lens-v1.0', '[]'::jsonb, 'm')")
                .param(goodHash).update()).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbcClient.sql(
                "INSERT INTO lens_comparisons (comparison_hash, paper_ids, prompt_version, synthesis_json, model_name, prompt_tokens) VALUES (?, ARRAY[1,2]::bigint[], 'diff-lens-v1.0', '{}'::jsonb, 'm', -1)")
                .param(goodHash).update()).isInstanceOf(DataIntegrityViolationException.class);
        String over64k = "{\"k\":\"" + "x".repeat(66000) + "\"}";
        assertThatThrownBy(() -> jdbcClient.sql(
                "INSERT INTO lens_comparisons (comparison_hash, paper_ids, prompt_version, synthesis_json, model_name) VALUES (?, ARRAY[1,2]::bigint[], 'diff-lens-v1.0', CAST(? AS jsonb), 'm')")
                .params(goodHash, over64k).update()).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbcClient.sql(
                "INSERT INTO author_trajectories (openalex_author_id, prompt_version, source_fingerprint, paper_ids, trajectory_json, model_name) VALUES ('A999', 'author-trajectory-v1.0', ?, ARRAY[1,2]::bigint[], '{}'::jsonb, 'm')")
                .param(goodHash).update()).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbcClient.sql(
                "INSERT INTO author_trajectories (openalex_author_id, prompt_version, source_fingerprint, paper_ids, trajectory_json, model_name) VALUES ('A1', '  ', ?, ARRAY[1,2]::bigint[], '{}'::jsonb, 'm')")
                .param(goodHash).update()).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbcClient.sql(
                "INSERT INTO author_trajectories (openalex_author_id, prompt_version, source_fingerprint, paper_ids, trajectory_json, model_name) VALUES ('A1', 'author-trajectory-v1.0', ?, ARRAY[1]::bigint[], '{}'::jsonb, 'm')")
                .param(goodHash).update()).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbcClient.sql(
                "INSERT INTO author_trajectories (openalex_author_id, prompt_version, source_fingerprint, paper_ids, trajectory_json, model_name) VALUES ('A1', 'author-trajectory-v1.0', ?, ARRAY[1,2,3,4,5,6,7]::bigint[], '{}'::jsonb, 'm')")
                .param(goodHash).update()).isInstanceOf(DataIntegrityViolationException.class);
        String over96k = "{\"k\":\"" + "x".repeat(99000) + "\"}";
        assertThatThrownBy(() -> jdbcClient.sql(
                "INSERT INTO author_trajectories (openalex_author_id, prompt_version, source_fingerprint, paper_ids, trajectory_json, model_name) VALUES ('A1', 'author-trajectory-v1.0', ?, ARRAY[1,2]::bigint[], CAST(? AS jsonb), 'm')")
                .params(goodHash, over96k).update()).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void coreSearchAndRecursiveCycleQueriesPlanCleanlyOnPostgreSql16() {
        List<String> searchPlan = jdbcClient.sql("""
                EXPLAIN
                SELECT id, title, published_year, citation_acceleration
                FROM papers
                WHERE search_vector @@ plainto_tsquery('english', 'retrieval')
                  AND domain_profile = 'CS_AI'
                  AND venue_tier = 'TOP_CONF'
                  AND published_year >= 2020
                  AND merged_into_id IS NULL
                  AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')
                ORDER BY citation_acceleration DESC, id DESC
                LIMIT 20
                """).query(String.class).list();
        assertThat(searchPlan).isNotEmpty();

        List<String> treePlan = jdbcClient.sql("""
                EXPLAIN
                WITH RECURSIVE tree(citing_paper_id, cited_paper_id, depth, base_edge_score) AS (
                    SELECT e.citing_paper_id, e.cited_paper_id, 1 AS depth, e.base_edge_score
                    FROM LATERAL (
                        SELECT citing_paper_id, cited_paper_id, base_edge_score
                        FROM citation_edges
                        WHERE citing_paper_id = 1
                        ORDER BY base_edge_score DESC, cited_paper_id ASC
                        LIMIT 25
                    ) e
                    UNION ALL
                    SELECT next_e.citing_paper_id, next_e.cited_paper_id, t.depth + 1, next_e.base_edge_score
                    FROM tree t
                    CROSS JOIN LATERAL (
                        SELECT citing_paper_id, cited_paper_id, base_edge_score
                        FROM citation_edges
                        WHERE citing_paper_id = t.cited_paper_id
                        ORDER BY base_edge_score DESC, cited_paper_id ASC
                        LIMIT CASE WHEN t.depth = 1 THEN 6 ELSE 3 END
                    ) next_e
                    WHERE t.depth < 3
                ) CYCLE cited_paper_id SET is_cycle USING path
                SELECT t.citing_paper_id, t.cited_paper_id, t.depth, t.base_edge_score, p.review_status
                FROM tree t
                JOIN papers p ON p.id = t.cited_paper_id
                WHERE NOT t.is_cycle
                """).query(String.class).list();
        assertThat(treePlan).isNotEmpty();
    }

    @Test
    void redis7ContainerRespondsToPingAndRoundTrip() {
        String pong = redisTemplate.getConnectionFactory().getConnection().ping();
        assertThat(pong).isEqualTo("PONG");
        redisTemplate.opsForValue().set("citelens:smoke", "ok");
        assertThat(redisTemplate.opsForValue().get("citelens:smoke")).isEqualTo("ok");
        redisTemplate.delete("citelens:smoke");
    }
}
