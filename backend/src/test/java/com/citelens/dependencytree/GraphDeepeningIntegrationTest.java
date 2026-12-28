package com.citelens.dependencytree;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.citelens.dependencytree.application.port.out.RelatedWorksQueryPort;
import com.citelens.dependencytree.domain.RelatedWorksResult;
import com.citelens.shared.domain.PaperId;
import com.citelens.support.AbstractIntegrationTest;
import java.sql.Connection;
import java.sql.Statement;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class GraphDeepeningIntegrationTest extends AbstractIntegrationTest {

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;
    private final RelatedWorksQueryPort relatedWorksQueryPort;
    private final DataSource dataSource;

    private long seedId;
    private long coCitedPriorId;
    private long derivativeId;
    private long retractedId;
    private long hop1MethodId;
    private long hop2ResultId;
    private long hop3BackgroundId;

    @Autowired
    GraphDeepeningIntegrationTest(
            MockMvc mockMvc,
            JdbcTemplate jdbcTemplate,
            StringRedisTemplate redisTemplate,
            RelatedWorksQueryPort relatedWorksQueryPort,
            DataSource dataSource
    ) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
        this.redisTemplate = redisTemplate;
        this.relatedWorksQueryPort = relatedWorksQueryPort;
        this.dataSource = dataSource;
    }

    @BeforeEach
    void seedGraph() {
        Set<String> keys = redisTemplate.keys("citelens:related:*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
        jdbcTemplate.execute("TRUNCATE TABLE outbox_events, analysis_jobs, paper_lenses, citation_edges, paper_external_ids, papers RESTART IDENTITY CASCADE");
        seedId = insertPaper("Seed Transformer Paper", 2022, "TOP_CONF", "VERIFIED_HIGH", 500, null);
        long sharedRef = insertPaper("Shared Foundation", 2017, "TOP_CONF", "VERIFIED_HIGH", 10000, null);
        coCitedPriorId = insertPaper("Co-cited Prior Work", 2021, "TOP_JOURNAL", "VERIFIED_HIGH", 800, null);
        long peerCiter = insertPaper("Peer Survey Citer", 2023, "TOP_CONF", "PEER_REVIEWED", 200, null);
        derivativeId = insertPaper("Derivative Coupling Paper", 2024, "TOP_CONF", "VERIFIED_HIGH", 150, null);

        insertEdge(seedId, sharedRef, true, "METHODOLOGY", 0.9f);
        insertEdge(derivativeId, sharedRef, true, "METHODOLOGY", 0.85f);
        insertEdge(peerCiter, seedId, true, "RESULT", 0.88f);
        insertEdge(peerCiter, coCitedPriorId, true, "RESULT", 0.86f);

        retractedId = insertPaper("Retracted Baseline", 2019, "TOP_JOURNAL", "RETRACTED", 900, "Data fabrication");
        hop1MethodId = insertPaper("Hop1 Method Follower", 2020, "TOP_CONF", "VERIFIED_HIGH", 300, null);
        hop2ResultId = insertPaper("Hop2 Result Follower", 2021, "TOP_JOURNAL", "PEER_REVIEWED", 180, null);
        hop3BackgroundId = insertPaper("Hop3 Background Study", 2023, "OTHER_VENUE", "PEER_REVIEWED", 40, null);

        insertEdge(hop1MethodId, retractedId, true, "METHODOLOGY", 0.95f);
        insertEdge(hop2ResultId, hop1MethodId, true, "RESULT", 0.9f);
        insertEdge(hop3BackgroundId, hop2ResultId, false, "BACKGROUND", 0.7f);
    }

    @Test
    void returnsRelatedWorksPriorAndDerivativeWithRedisCacheHitAnd404() throws Exception {
        mockMvc.perform(get("/api/v1/papers/" + seedId + "/related-works").param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seedPaperId").value(seedId))
                .andExpect(jsonPath("$.cacheHit").value(false))
                .andExpect(jsonPath("$.timedOutFallback").value(false))
                .andExpect(jsonPath("$.priorWorks[0].paperId").value(coCitedPriorId))
                .andExpect(jsonPath("$.derivativeWorks[0].paperId").value(derivativeId));

        mockMvc.perform(get("/api/v1/papers/" + seedId + "/related-works").param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cacheHit").value(true));

        mockMvc.perform(get("/api/v1/papers/999999/related-works"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PAPER_NOT_FOUND"));
    }

    @Test
    void relatedWorksFallsBackCleanlyWithout25P02OnStatementTimeout() throws Exception {
        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<?> holder = executor.submit(() -> {
            try (Connection conn = dataSource.getConnection()) {
                conn.setAutoCommit(false);
                try (Statement st = conn.createStatement()) {
                    st.execute("LOCK TABLE citation_edges IN ACCESS EXCLUSIVE MODE");
                }
                locked.countDown();
                release.await(5, TimeUnit.SECONDS);
                conn.rollback();
            }
            return null;
        });

        try {
            assertThat(locked.await(5, TimeUnit.SECONDS)).isTrue();
            Optional<RelatedWorksResult> fallback = relatedWorksQueryPort.findRelatedWorks(new PaperId(seedId), 10);
            assertThat(fallback).isPresent();
            assertThat(fallback.get().timedOutFallback()).isTrue();
            assertThat(fallback.get().priorWorks()).isEmpty();
        } finally {
            release.countDown();
            holder.get(5, TimeUnit.SECONDS);
            executor.shutdownNow();
        }

        Optional<RelatedWorksResult> recovered = relatedWorksQueryPort.findRelatedWorks(new PaperId(seedId), 10);
        assertThat(recovered).isPresent();
        assertThat(recovered.get().timedOutFallback()).isFalse();
        assertThat(recovered.get().priorWorks()).hasSize(1);
    }

    @Test
    void returnsThreeHopRetractionBlastRadiusAndCriticalDependencyCount() throws Exception {
        mockMvc.perform(get("/api/v1/papers/" + retractedId + "/retraction-impact").param("hops", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seedPaperId").value(retractedId))
                .andExpect(jsonPath("$.seedReviewStatus").value("RETRACTED"))
                .andExpect(jsonPath("$.retractionReason").value("Data fabrication"))
                .andExpect(jsonPath("$.totalImpactedPapers").value(3))
                .andExpect(jsonPath("$.criticalMethodOrResultCount").value(2))
                .andExpect(jsonPath("$.countsByHop['1']").value(1))
                .andExpect(jsonPath("$.countsByHop['2']").value(1))
                .andExpect(jsonPath("$.countsByHop['3']").value(1))
                .andExpect(jsonPath("$.impactedPapers[0].paperId").value(hop1MethodId))
                .andExpect(jsonPath("$.impactedPapers[0].criticalDependency").value(true));

        mockMvc.perform(get("/api/v1/papers/" + retractedId + "/retraction-impact").param("hops", "5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));

        mockMvc.perform(get("/api/v1/papers/999999/retraction-impact"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PAPER_NOT_FOUND"));
    }

    private long insertPaper(String title, int year, String tier, String status, int cit, String reason) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO papers (title, published_date, published_year, venue_tier, review_status, citation_count, retraction_reason)
                VALUES (?, make_date(?, 6, 1), ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, title, year, year, tier, status, cit, reason);
    }

    private void insertEdge(long citing, long cited, boolean influential, String intent, float score) {
        jdbcTemplate.update("""
                INSERT INTO citation_edges (citing_paper_id, cited_paper_id, is_influential, intent_type, base_edge_score)
                VALUES (?, ?, ?, ?, ?)
                """, citing, cited, influential, intent, score);
    }
}
