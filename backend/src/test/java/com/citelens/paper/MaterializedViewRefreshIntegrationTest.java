package com.citelens.paper;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.citelens.support.AbstractIntegrationTest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class MaterializedViewRefreshIntegrationTest extends AbstractIntegrationTest {
    private static final String LOCK_KEY = "citelens_mv_refresh";

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private final DataSource dataSource;

    @Autowired
    MaterializedViewRefreshIntegrationTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate, DataSource dataSource) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
        this.dataSource = dataSource;
    }

    @BeforeEach
    void seedMinimalPaperAndEdge() {
        jdbcTemplate.execute("TRUNCATE TABLE citation_edges, paper_external_ids, papers RESTART IDENTITY CASCADE");
        jdbcTemplate.update("""
                INSERT INTO papers (title, published_year, venue_tier, domain_profile, document_type, review_status, citation_count)
                VALUES ('Foundation Paper', 2020, 'TOP_CONF', 'CS_AI', 'CONFERENCE_MAIN', 'VERIFIED_HIGH', 100),
                       ('Followup Paper', 2024, 'TOP_CONF', 'CS_AI', 'CONFERENCE_MAIN', 'PEER_REVIEWED', 25)
                """);
        jdbcTemplate.update("""
                INSERT INTO citation_edges (citing_paper_id, cited_paper_id, is_influential, intent_type, base_edge_score)
                VALUES (2, 1, TRUE, 'METHODOLOGY', 0.90)
                """);
    }

    @Test
    void refreshesFacetAndHubMaterializedViewsConcurrently() throws Exception {
        mockMvc.perform(post("/api/v1/admin/views/refresh"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshedViews",
                        containsInAnyOrder("mv_paper_facet_stats", "mv_citation_hub_stats")))
                .andExpect(jsonPath("$.facetRows").value(2))
                .andExpect(jsonPath("$.hubRows").value(1));
    }

    @Test
    void returns409ConflictWhenAdvisoryLockIsAlreadyHeldAndSucceedsAfterRelease() throws Exception {
        try (Connection holder = dataSource.getConnection()) {
            try (PreparedStatement lockPs = holder.prepareStatement("SELECT pg_advisory_lock(hashtext(?))")) {
                lockPs.setString(1, LOCK_KEY);
                lockPs.executeQuery();
            }
            try {
                mockMvc.perform(post("/api/v1/admin/views/refresh"))
                        .andExpect(status().isConflict())
                        .andExpect(jsonPath("$.errorCode").value("CONFLICT"));
            } finally {
                try (PreparedStatement unlockPs = holder.prepareStatement("SELECT pg_advisory_unlock(hashtext(?))")) {
                    unlockPs.setString(1, LOCK_KEY);
                    unlockPs.executeQuery();
                }
            }
        }

        mockMvc.perform(post("/api/v1/admin/views/refresh"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.facetRows").value(2));
    }
}
