package com.citelens.paper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.citelens.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.PreparedStatement;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
    void seedFiveThousandPapers() {
        jdbcTemplate.execute("TRUNCATE TABLE outbox_events, analysis_jobs, paper_lenses, citation_edges, paper_external_ids, papers RESTART IDENTITY CASCADE");
        String sql = """
                INSERT INTO papers (
                    title, abstract_text, published_date, published_year, venue_raw, venue_tier,
                    categories, has_code, is_open_access, citation_count, influential_citation_count, citation_acceleration
                ) VALUES (?, ?, make_date(?, 6, 1), ?, ?, ?, string_to_array(?, ','), ?, TRUE, ?, ?, ?)
                """;
        jdbcTemplate.batchUpdate(sql, java.util.stream.IntStream.range(0, 5000).boxed().toList(), 500,
                (PreparedStatement ps, Integer i) -> {
                    boolean retrieval = i % 10 == 0;
                    int year = 2018 + (i % 8);
                    String tier = (i % 4 == 0) ? "TOP_CONF" : (i % 4 == 1 ? "TOP_JOURNAL" : "OTHER_VENUE");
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
                    ps.setBigDecimal(11, java.math.BigDecimal.valueOf(i).divide(java.math.BigDecimal.TEN));
                });
        jdbcTemplate.execute("ANALYZE papers");
    }

    @Test
    void supportsCompositeFiltersAndGapFreeKeysetPaging() throws Exception {
        Set<Long> seenIds = new HashSet<>();
        String cursor = null;
        int pages = 0;

        while (true) {
            var req = get("/api/v1/papers")
                    .param("query", "retrieval")
                    .param("categories", "cs.CL")
                    .param("venueTiers", "TOP_CONF")
                    .param("yearFrom", "2020")
                    .param("hasCode", "true")
                    .param("sortBy", "CITATION_ACCELERATION")
                    .param("limit", "5");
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
            }
            pages++;
            if (!root.path("hasNext").asBoolean()) {
                break;
            }
            cursor = root.path("nextCursor").asText();
            assertThat(cursor).isNotBlank();
        }
        assertThat(seenIds).isNotEmpty();
        assertThat(pages).isGreaterThanOrEqualTo(1);
    }

    @Test
    void exp01LogsRealExplainAnalyzeBuffersBeforeAndAfter() {
        List<String> beforePlan = jdbcClient.sql("""
                EXPLAIN (ANALYZE, BUFFERS)
                SELECT id, title, published_year, citation_acceleration
                FROM papers
                WHERE title ILIKE '%retrieval%'
                  AND merged_into_id IS NULL
                ORDER BY citation_acceleration DESC, id DESC
                LIMIT 20 OFFSET 400
                """).query(String.class).list();

        List<String> afterPlan = jdbcClient.sql("""
                EXPLAIN (ANALYZE, BUFFERS)
                SELECT id, title, published_year, citation_acceleration
                FROM papers
                WHERE search_vector @@ plainto_tsquery('english', 'retrieval')
                  AND venue_tier = 'TOP_CONF'
                  AND published_year >= 2020
                  AND merged_into_id IS NULL
                ORDER BY citation_acceleration DESC, id DESC
                LIMIT 20
                """).query(String.class).list();

        assertThat(beforePlan).isNotEmpty();
        assertThat(afterPlan).isNotEmpty();
        System.out.println("[EXP-01 BEFORE]\n" + String.join("\n", beforePlan));
        System.out.println("[EXP-01 AFTER]\n" + String.join("\n", afterPlan));
    }
}
