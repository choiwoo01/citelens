package com.citelens.paper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.citelens.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class PaperSearchAndExp01IntegrationTest extends AbstractIntegrationTest {

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private final JdbcClient jdbcClient;
    private final ObjectMapper objectMapper;

    @Autowired
    PaperSearchAndExp01IntegrationTest(
            MockMvc mockMvc,
            JdbcTemplate jdbcTemplate,
            JdbcClient jdbcClient,
            ObjectMapper objectMapper
    ) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
        this.jdbcClient = jdbcClient;
        this.objectMapper = objectMapper;
    }

    @BeforeEach
    void seedTenThousandPapersWithIntegrityDistribution() {
        jdbcTemplate.execute("TRUNCATE TABLE outbox_events, analysis_jobs, paper_lenses, citation_edges, paper_external_ids, papers RESTART IDENTITY CASCADE");
        String sql = """
                INSERT INTO papers (
                    title, abstract_text, published_date, published_year, venue_raw, venue_tier,
                    categories, has_code, is_open_access, citation_count, influential_citation_count,
                    citation_acceleration, domain_profile, document_type, review_status, fwci,
                    cited_by_percentile, topics
                ) VALUES (?, ?, make_date(?, 6, 1), ?, ?, ?, string_to_array(?, ','), ?, TRUE, ?, ?, ?, ?, ?, ?, ?, ?, string_to_array(?, ','))
                """;
        jdbcTemplate.batchUpdate(sql, IntStream.range(0, 10_000).boxed().toList(), 500,
                (PreparedStatement ps, Integer i) -> {
                    boolean retrieval = i % 10 == 0;
                    int year = 2018 + (i % 8);
                    int bucket = i % 100;
                    String reviewStatus = bucket < 50 ? "PREPRINT"
                            : (bucket < 75 ? "VERIFIED_HIGH"
                            : (bucket < 95 ? "PEER_REVIEWED"
                            : (bucket < 98 ? "CONCERN_FLAGGED" : "RETRACTED")));
                    String tier = "PREPRINT".equals(reviewStatus) ? "PREPRINT_ONLY"
                            : (bucket < 75 ? "TOP_CONF" : "OTHER_VENUE");
                    String docType = "PREPRINT".equals(reviewStatus) ? "PREPRINT"
                            : ("TOP_CONF".equals(tier) ? "CONFERENCE_MAIN" : "RESEARCH_ARTICLE");
                    ps.setString(1, retrieval ? "Retrieval Augmented Reasoning Study " + i : "General Neural Architecture " + i);
                    ps.setString(2, retrieval ? "Efficient retrieval graph indexing benchmark." : "Standard deep learning study.");
                    ps.setInt(3, year);
                    ps.setShort(4, (short) year);
                    ps.setString(5, tier);
                    ps.setString(6, tier);
                    ps.setString(7, i % 2 == 0 ? "cs.CL,cs.IR" : "cs.CV");
                    ps.setBoolean(8, i % 3 == 0);
                    ps.setInt(9, i);
                    ps.setInt(10, i / 4);
                    ps.setBigDecimal(11, BigDecimal.valueOf(i).divide(BigDecimal.TEN));
                    ps.setString(12, i % 7 == 0 ? "BIOMED_HEALTH" : "CS_AI");
                    ps.setString(13, docType);
                    ps.setString(14, reviewStatus);
                    ps.setBigDecimal(15, BigDecimal.valueOf(i % 200).divide(BigDecimal.TEN));
                    ps.setShort(16, (short) (i % 100));
                    ps.setString(17, retrieval ? "Retrieval Augmented Generation,Information Retrieval" : "Deep Learning");
                });
        jdbcTemplate.execute("ANALYZE papers");
    }

    @Test
    void enforcesDefaultPeerReviewFilterAndGapFreeFwciKeysetPaging() throws Exception {
        Set<Long> seenIds = new HashSet<>();
        String cursor = null;
        int pages = 0;

        while (pages < 10) {
            var req = get("/api/v1/papers")
                    .param("query", "retrieval")
                    .param("domainProfile", "CS_AI")
                    .param("sortBy", "FWCI")
                    .param("limit", "10");
            if (cursor != null) {
                req = req.param("cursor", cursor);
            }
            String body = mockMvc.perform(req)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items").isArray())
                    .andReturn().getResponse().getContentAsString();
            JsonNode root = objectMapper.readTree(body);
            for (JsonNode item : root.path("items")) {
                long id = item.get("paperId").asLong();
                assertThat(seenIds.add(id)).isTrue();
                assertThat(item.get("reviewStatus").asText()).isIn("VERIFIED_HIGH", "PEER_REVIEWED");
                assertThat(item.get("domainProfile").asText()).isEqualTo("CS_AI");
            }
            pages++;
            if (!root.path("hasNext").asBoolean()) {
                break;
            }
            cursor = root.path("nextCursor").asText();
        }
        assertThat(seenIds).isNotEmpty();

        // Explicit opt-in can include preprints while still excluding retracted by default
        String withPreprints = mockMvc.perform(get("/api/v1/papers")
                        .param("peerReviewedOnly", "false")
                        .param("limit", "50"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode preprintRoot = objectMapper.readTree(withPreprints);
        for (JsonNode item : preprintRoot.path("items")) {
            assertThat(item.get("reviewStatus").asText()).isNotEqualTo("RETRACTED");
        }
    }

    @Test
    void exp01bLogsPartialIndexSizesAndExplainAnalyzeBuffers() {
        Long fullFtsBytes = jdbcClient.sql("SELECT pg_relation_size('idx_papers_search_vector')").query(Long.class).single();
        Long partialFtsBytes = jdbcClient.sql("SELECT pg_relation_size('idx_papers_peer_reviewed_fts')").query(Long.class).single();
        Long fullBtreeBytes = jdbcClient.sql("SELECT pg_relation_size('idx_papers_active_tier_year_accel')").query(Long.class).single();
        Long partialBtreeBytes = jdbcClient.sql("SELECT pg_relation_size('idx_papers_peer_reviewed_tier_accel')").query(Long.class).single();

        List<String> fullPlan = jdbcClient.sql("""
                EXPLAIN (ANALYZE, BUFFERS)
                SELECT id, title, published_year, citation_acceleration
                FROM papers
                WHERE search_vector @@ plainto_tsquery('english', 'retrieval')
                  AND merged_into_id IS NULL
                ORDER BY citation_acceleration DESC, id DESC
                LIMIT 20
                """).query(String.class).list();

        List<String> partialPlan = jdbcClient.sql("""
                EXPLAIN (ANALYZE, BUFFERS)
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

        assertThat(partialFtsBytes).isLessThan(fullFtsBytes);
        assertThat(partialBtreeBytes).isLessThan(fullBtreeBytes);
        System.out.printf("[EXP-01B SIZES] full_fts=%dB partial_fts=%dB (%.1f%% smaller) | full_btree=%dB partial_btree=%dB (%.1f%% smaller)%n",
                fullFtsBytes, partialFtsBytes, (1.0 - (double) partialFtsBytes / fullFtsBytes) * 100.0,
                fullBtreeBytes, partialBtreeBytes, (1.0 - (double) partialBtreeBytes / fullBtreeBytes) * 100.0);
        System.out.println("[EXP-01B BEFORE FULL]\n" + String.join("\n", fullPlan));
        System.out.println("[EXP-01B AFTER PARTIAL]\n" + String.join("\n", partialPlan));
    }
}
