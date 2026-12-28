package com.citelens.dependencytree;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.citelens.support.AbstractIntegrationTest;
import java.sql.Connection;
import java.sql.Statement;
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
    private final DataSource dataSource;

    private long seedId;
    private long coCitedPriorId;
    private long derivativeId;
    private long retractedId;
    private long hop1MethodId;
    private long hop1ContrastingId;
    private long hop2ResultId;
    private long hop3BackgroundId;

    @Autowired
    GraphDeepeningIntegrationTest(
            MockMvc mockMvc,
            JdbcTemplate jdbcTemplate,
            StringRedisTemplate redisTemplate,
            DataSource dataSource
    ) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
        this.redisTemplate = redisTemplate;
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
        long retractedPrior = insertPaper("Retracted Co-cited", 2021, "TOP_JOURNAL", "RETRACTED", 9000, "Error");
        long noisePrior = insertPaper("Noise Co-cited", 2021, "OTHER_VENUE", "EXCLUDED_NOISE", 9000, null);
        long peerCiter = insertPaper("Peer Survey Citer", 2023, "TOP_CONF", "PEER_REVIEWED", 200, null);
        derivativeId = insertPaper("Derivative Coupling Paper", 2024, "TOP_CONF", "VERIFIED_HIGH", 150, null);

        insertEdge(seedId, sharedRef, true, "METHODOLOGY", 0.9f, "SUPPORTING");
        insertEdge(derivativeId, sharedRef, true, "METHODOLOGY", 0.85f, "SUPPORTING");
        insertEdge(peerCiter, seedId, true, "RESULT", 0.88f, "MENTIONING");
        insertEdge(peerCiter, coCitedPriorId, true, "RESULT", 0.86f, "MENTIONING");
        insertEdge(peerCiter, retractedPrior, true, "RESULT", 0.80f, "MENTIONING");
        insertEdge(peerCiter, noisePrior, true, "RESULT", 0.80f, "MENTIONING");

        retractedId = insertPaper("Retracted Baseline", 2019, "TOP_JOURNAL", "RETRACTED", 900, "Data fabrication");
        hop1MethodId = insertPaper("Hop1 Method Follower", 2020, "TOP_CONF", "VERIFIED_HIGH", 300, null);
        hop1ContrastingId = insertPaper("Hop1 Refuting Study", 2020, "TOP_CONF", "VERIFIED_HIGH", 250, null);
        hop2ResultId = insertPaper("Hop2 Result Follower", 2021, "TOP_JOURNAL", "PEER_REVIEWED", 180, null);
        hop3BackgroundId = insertPaper("Hop3 Background Study", 2023, "OTHER_VENUE", "PEER_REVIEWED", 40, null);

        insertEdge(hop1MethodId, retractedId, true, "METHODOLOGY", 0.95f, "SUPPORTING");
        insertEdge(hop1ContrastingId, retractedId, true, "METHODOLOGY", 0.92f, "CONTRASTING");
        insertEdge(hop2ResultId, hop1MethodId, true, "RESULT", 0.9f, "SUPPORTING");
        // Alternate slower diamond path (hop=2 background) and cycle edge back to retractedId
        insertEdge(hop2ResultId, hop1ContrastingId, false, "BACKGROUND", 0.5f, "MENTIONING");
        insertEdge(retractedId, hop2ResultId, false, "BACKGROUND", 0.4f, "MENTIONING");
        insertEdge(hop3BackgroundId, hop2ResultId, false, "BACKGROUND", 0.7f, "MENTIONING");
    }

    @Test
    void returnsRelatedWorksPriorAndDerivativeExcludesInvalidAndValidatesBounds() throws Exception {
        mockMvc.perform(get("/api/v1/papers/" + seedId + "/related-works").param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seedPaperId").value(seedId))
                .andExpect(jsonPath("$.cacheHit").value(false))
                .andExpect(jsonPath("$.timedOutFallback").value(false))
                .andExpect(jsonPath("$.priorWorks.length()").value(1))
                .andExpect(jsonPath("$.priorWorks[0].paperId").value(coCitedPriorId))
                .andExpect(jsonPath("$.priorWorks[0].sharedCitationCount").value(1))
                .andExpect(jsonPath("$.derivativeWorks.length()").value(1))
                .andExpect(jsonPath("$.derivativeWorks[0].paperId").value(derivativeId))
                .andExpect(jsonPath("$.derivativeWorks[0].sharedCitationCount").value(1));

        mockMvc.perform(get("/api/v1/papers/" + seedId + "/related-works").param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cacheHit").value(true));

        mockMvc.perform(get("/api/v1/papers/" + seedId + "/related-works").param("limit", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
        mockMvc.perform(get("/api/v1/papers/" + seedId + "/related-works").param("limit", "20"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
        mockMvc.perform(get("/api/v1/papers/" + seedId + "/retraction-impact").param("hops", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
        mockMvc.perform(get("/api/v1/papers/999999/related-works"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PAPER_NOT_FOUND"));
    }

    @Test
    void relatedWorksHttpFallsBackWithout25P02AndDoesNotPoisonRedisCache() throws Exception {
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
            mockMvc.perform(get("/api/v1/papers/" + seedId + "/related-works").param("limit", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.timedOutFallback").value(true))
                    .andExpect(jsonPath("$.cacheHit").value(false))
                    .andExpect(jsonPath("$.priorWorks").isEmpty());
            assertThat(redisTemplate.hasKey("citelens:related:v1:" + seedId + ":10")).isFalse();
        } finally {
            release.countDown();
            holder.get(5, TimeUnit.SECONDS);
            executor.shutdownNow();
        }

        mockMvc.perform(get("/api/v1/papers/" + seedId + "/related-works").param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timedOutFallback").value(false))
                .andExpect(jsonPath("$.cacheHit").value(false))
                .andExpect(jsonPath("$.priorWorks.length()").value(1));
        assertThat(redisTemplate.hasKey("citelens:related:v1:" + seedId + ":10")).isTrue();
    }

    @Test
    void returnsRetractionBlastRadiusWithCycleDedupeContrastingAndHopLimits() throws Exception {
        mockMvc.perform(get("/api/v1/papers/" + retractedId + "/retraction-impact").param("hops", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seedPaperId").value(retractedId))
                .andExpect(jsonPath("$.seedReviewStatus").value("RETRACTED"))
                .andExpect(jsonPath("$.retractionReason").value("Data fabrication"))
                .andExpect(jsonPath("$.truncated").value(false))
                .andExpect(jsonPath("$.totalImpactedPapers").value(4))
                .andExpect(jsonPath("$.criticalMethodOrResultCount").value(2))
                .andExpect(jsonPath("$.countsByHop['1']").value(2))
                .andExpect(jsonPath("$.countsByHop['2']").value(1))
                .andExpect(jsonPath("$.countsByHop['3']").value(1))
                .andExpect(jsonPath("$.impactedPapers[0].paperId").value(hop1MethodId))
                .andExpect(jsonPath("$.impactedPapers[0].criticalDependency").value(true))
                .andExpect(jsonPath("$.impactedPapers[?(@.paperId == " + hop1ContrastingId + ")].criticalDependency")
                        .value(org.hamcrest.Matchers.contains(false)))
                .andExpect(jsonPath("$.impactedPapers[?(@.paperId == " + hop2ResultId + ")].intentType")
                        .value(org.hamcrest.Matchers.contains("RESULT")));

        mockMvc.perform(get("/api/v1/papers/" + retractedId + "/retraction-impact").param("hops", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalImpactedPapers").value(2));
        mockMvc.perform(get("/api/v1/papers/" + retractedId + "/retraction-impact").param("hops", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalImpactedPapers").value(3));

        mockMvc.perform(get("/api/v1/papers/" + retractedId + "/retraction-impact").param("hops", "5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
        mockMvc.perform(get("/api/v1/papers/999999/retraction-impact"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PAPER_NOT_FOUND"));
    }

    @Test
    void retractionImpactTruncatesAt100HandlesTimeoutAndPreservesMvc4xx() throws Exception {
        // MVC 4xx errors must NOT be swallowed into 500 INTERNAL_ERROR (F-24)
        mockMvc.perform(get("/api/v1/unknown-route-check"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/papers/" + seedId + "/related-works"))
                .andExpect(status().isMethodNotAllowed());
        mockMvc.perform(post("/api/v1/filter-assist/preview")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{malformed"))
                .andExpect(status().isBadRequest());

        // 101 total hop-1/2 papers -> truncated=true capped at 100 (F-25)
        long hubRetracted = insertPaper("Hub Retracted Paper", 2018, "TOP_JOURNAL", "RETRACTED", 5000, "Duplicate data");
        for (int i = 0; i < 25; i++) {
            long h1 = insertPaper("Hub H1 " + i, 2019, "TOP_CONF", "VERIFIED_HIGH", 100 + i, null);
            insertEdge(h1, hubRetracted, true, "METHODOLOGY", 0.9f, "SUPPORTING");
            for (int j = 0; j < 4; j++) {
                long h2 = insertPaper("Hub H2 " + i + "-" + j, 2021, "OTHER_VENUE", "PEER_REVIEWED", 20, null);
                insertEdge(h2, h1, false, "BACKGROUND", 0.7f, "MENTIONING");
            }
        }
        mockMvc.perform(get("/api/v1/papers/" + hubRetracted + "/retraction-impact").param("hops", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.truncated").value(true))
                .andExpect(jsonPath("$.totalImpactedPapers").value(100))
                .andExpect(jsonPath("$.impactedPapers.length()").value(100));

        // 57014 timeout fallback returns truncated=true and preserves seeded metadata (F-25, F-26)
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
            mockMvc.perform(get("/api/v1/papers/" + retractedId + "/retraction-impact").param("hops", "3"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.truncated").value(true))
                    .andExpect(jsonPath("$.totalImpactedPapers").value(0))
                    .andExpect(jsonPath("$.seedTitle").value("Retracted Baseline"))
                    .andExpect(jsonPath("$.seedReviewStatus").value("RETRACTED"));
        } finally {
            release.countDown();
            holder.get(5, TimeUnit.SECONDS);
            executor.shutdownNow();
        }
    }

    private long insertPaper(String title, int year, String tier, String status, int cit, String reason) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO papers (title, published_date, published_year, venue_tier, review_status, citation_count, retraction_reason)
                VALUES (?, make_date(?, 6, 1), ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, title, year, year, tier, status, cit, reason);
    }

    private void insertEdge(long citing, long cited, boolean influential, String intent, float score, String stance) {
        jdbcTemplate.update("""
                INSERT INTO citation_edges (citing_paper_id, cited_paper_id, is_influential, intent_type, base_edge_score, citation_stance)
                VALUES (?, ?, ?, ?, ?, ?)
                """, citing, cited, influential, intent, score, stance);
    }
}
