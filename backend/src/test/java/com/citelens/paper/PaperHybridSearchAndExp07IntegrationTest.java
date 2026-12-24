package com.citelens.paper;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.citelens.paper.domain.EmbeddingVector;
import com.citelens.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class PaperHybridSearchAndExp07IntegrationTest extends AbstractIntegrationTest {

    static final WireMockServer WIREMOCK = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());

    static {
        WIREMOCK.start();
    }

    @DynamicPropertySource
    static void overrideGeminiEmbedding(DynamicPropertyRegistry registry) {
        registry.add("citelens.llm.gemini.base-url", WIREMOCK::baseUrl);
        registry.add("citelens.llm.gemini.api-key", () -> "test-embed-key");
        registry.add("citelens.llm.gemini.embedding-model", () -> "gemini-embedding-2");
        registry.add("citelens.llm.gemini.embedding-dimensions", () -> "768");
    }

    @AfterAll
    static void stopWireMock() {
        WIREMOCK.stop();
    }

    private record EvalQuery(String text, String synonymTitle, String synonymAbstract, int clusterId) {}

    private static final List<EvalQuery> EVAL_QUERIES = List.of(
            new EvalQuery("sub-quadratic long-context memory", "Sparse Token Routing for KV Cache Compression", "Linear scaling attention via dynamic eviction.", 0),
            new EvalQuery("hallucination prevention factual grounding", "Verbatim Citation Anchoring with Sentence Verification", "Suppressing fabricated statements using source alignment.", 1),
            new EvalQuery("low-latency parameter efficient adaptation", "Rank-Decomposed Adapter Matrices for Edge Inference", "Adapting foundation weights with minimal VRAM overhead.", 2),
            new EvalQuery("distributed consensus fault tolerance", "Byzantine Quorum Recovery under Partitioned Links", "Ensuring replicated log safety amid node crashes.", 3),
            new EvalQuery("zero-shot cross-lingual transfer", "Shared Multilingual Subspace Alignment Without Parallel Data", "Projecting unseen scripts into unified representations.", 4),
            new EvalQuery("gradient variance reduction optimization", "Curvature-Aware Stochastic Step Calibration", "Stabilizing noisy minibatch updates across deep layers.", 5),
            new EvalQuery("federated privacy preserving training", "Differentially Private Client Aggregation Protocols", "Bounding membership leakage during decentralized updates.", 6),
            new EvalQuery("citation graph hub explosion mitigation", "Degree-Bounded Recursive Traversal with Cycle Guards", "Pruning high-fanout ancestor nodes in bibliographic DAGs.", 7)
    );

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private final JdbcClient jdbcClient;
    private final ObjectMapper objectMapper;
    private final Map<Integer, Set<Long>> groundTruthIds = new HashMap<>();

    @Autowired
    PaperHybridSearchAndExp07IntegrationTest(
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
    void seedTwoThousandPapersWithVectors() {
        WIREMOCK.resetAll();
        groundTruthIds.clear();
        jdbcTemplate.execute("TRUNCATE TABLE outbox_events, analysis_jobs, paper_lenses, citation_edges, paper_external_ids, papers RESTART IDENTITY CASCADE");

        String sql = """
                INSERT INTO papers (
                    title, abstract_text, published_date, published_year, venue_raw, venue_tier,
                    categories, has_code, is_open_access, citation_count, influential_citation_count,
                    citation_acceleration, domain_profile, document_type, review_status, fwci,
                    cited_by_percentile, topics, embedding, embedding_model
                ) VALUES (
                    ?, ?, make_date(?, 5, 10), ?, ?, ?, ARRAY['cs.CL'], ?, TRUE, ?, ?, ?, 'CS_AI',
                    ?, ?, ?, 85, ARRAY['Machine Learning'], CAST(? AS vector), 'gemini-embedding-2'
                )
                """;

        List<Object[]> rows = new ArrayList<>(2_000);
        // 40 vocabulary-mismatch ground-truth peer-reviewed papers (8 queries * 5 papers each)
        for (EvalQuery q : EVAL_QUERIES) {
            for (int k = 0; k < 5; k++) {
                String vec = buildClusterVector(q.clusterId(), k * 0.01f).toPgVectorLiteral();
                rows.add(new Object[]{
                        q.synonymTitle() + " Variant " + k,
                        q.synonymAbstract(),
                        2023 + (k % 2), 2023 + (k % 2),
                        "NeurIPS", "TOP_CONF", k % 2 == 0, 120 + k * 10, 30 + k,
                        BigDecimal.valueOf(8.5 + k), "CONFERENCE_MAIN", "VERIFIED_HIGH",
                        BigDecimal.valueOf(4.2 + k * 0.3), vec
                });
            }
        }
        // 1,460 peer-reviewed distractors (orthogonal vector dims 640..767)
        for (int i = 0; i < 1_460; i++) {
            int distractorCluster = 640 + (i % 120);
            String vec = buildBasisVector(distractorCluster, (i % 7) * 0.02f).toPgVectorLiteral();
            rows.add(new Object[]{
                    "General Benchmark Study " + i,
                    "Standard empirical evaluation on vision and tabular datasets " + i,
                    2018 + (i % 7), 2018 + (i % 7),
                    "ICML", "TOP_CONF", i % 3 == 0, 50 + (i % 200), 10,
                    BigDecimal.valueOf(1.5 + (i % 10) * 0.2), "CONFERENCE_MAIN",
                    i % 2 == 0 ? "VERIFIED_HIGH" : "PEER_REVIEWED",
                    BigDecimal.valueOf(1.2 + (i % 5) * 0.1), vec
            });
        }
        // 500 preprints / retracted papers sharing exact target vectors (must NEVER leak into peer-reviewed results)
        for (int i = 0; i < 500; i++) {
            int qCluster = i % EVAL_QUERIES.size();
            String vec = buildClusterVector(qCluster, 0.001f).toPgVectorLiteral();
            String status = i % 5 == 0 ? "RETRACTED" : "PREPRINT";
            rows.add(new Object[]{
                    "Unverified Draft " + i,
                    "Preliminary draft matching vector cluster " + qCluster,
                    2024, 2024,
                    "arXiv", "PREPRINT_ONLY", false, 5, 0,
                    BigDecimal.ONE, "PREPRINT", status, BigDecimal.ONE, vec
            });
        }

        jdbcTemplate.batchUpdate(sql, rows, 200, (PreparedStatement ps, Object[] r) -> {
            ps.setString(1, (String) r[0]);
            ps.setString(2, (String) r[1]);
            ps.setInt(3, (Integer) r[2]);
            ps.setShort(4, ((Integer) r[3]).shortValue());
            ps.setString(5, (String) r[4]);
            ps.setString(6, (String) r[5]);
            ps.setBoolean(7, (Boolean) r[6]);
            ps.setInt(8, (Integer) r[7]);
            ps.setInt(9, (Integer) r[8]);
            ps.setBigDecimal(10, (BigDecimal) r[9]);
            ps.setString(11, (String) r[10]);
            ps.setString(12, (String) r[11]);
            ps.setBigDecimal(13, (BigDecimal) r[12]);
            ps.setString(14, (String) r[13]);
        });
        jdbcTemplate.execute("ANALYZE papers");

        for (int qIdx = 0; qIdx < EVAL_QUERIES.size(); qIdx++) {
            long startId = qIdx * 5L + 1L;
            groundTruthIds.put(qIdx, Set.of(startId, startId + 1, startId + 2, startId + 3, startId + 4));
        }
    }

    @Test
    void exp07HybridRrfDramaticallyImprovesRecallAndMrrUsingPartialHnsw() throws Exception {
        double beforeRecallSum = 0.0;
        double beforeMrrSum = 0.0;
        int beforeHits = 0;
        double afterRecallSum = 0.0;
        double afterMrrSum = 0.0;
        int afterHits = 0;
        List<Double> beforeLatenciesMs = new ArrayList<>();
        List<Double> afterLatenciesMs = new ArrayList<>();

        // Warm-up + evaluate all 8 vocabulary-mismatch queries
        for (int pass = 0; pass < 4; pass++) {
            for (int qIdx = 0; qIdx < EVAL_QUERIES.size(); qIdx++) {
                EvalQuery q = EVAL_QUERIES.get(qIdx);
                stubEmbeddingResponse(buildClusterVector(q.clusterId(), 0.0f));

                long t0 = System.nanoTime();
                String lexBody = mockMvc.perform(get("/api/v1/papers")
                                .param("query", q.text())
                                .param("domainProfile", "CS_AI")
                                .param("hybrid", "false")
                                .param("limit", "10"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.searchMode").value("LEXICAL"))
                        .andReturn().getResponse().getContentAsString();
                double lexMs = (System.nanoTime() - t0) / 1_000_000.0;

                long t1 = System.nanoTime();
                String hybBody = mockMvc.perform(get("/api/v1/papers")
                                .param("query", q.text())
                                .param("domainProfile", "CS_AI")
                                .param("hybrid", "true")
                                .param("limit", "10"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.searchMode").value("HYBRID_RRF"))
                        .andReturn().getResponse().getContentAsString();
                double hybMs = (System.nanoTime() - t1) / 1_000_000.0;

                JsonNode hybRoot = objectMapper.readTree(hybBody);
                for (JsonNode item : hybRoot.path("items")) {
                    assertThat(item.get("reviewStatus").asText()).isIn("VERIFIED_HIGH", "PEER_REVIEWED");
                }

                if (pass == 0) {
                    continue; // discard warm-up pass
                }
                beforeLatenciesMs.add(lexMs);
                afterLatenciesMs.add(hybMs);

                if (pass == 1) {
                    Set<Long> truth = groundTruthIds.get(qIdx);
                    List<Long> lexIds = extractIds(lexBody);
                    List<Long> hybIds = extractIds(hybBody);
                    double bRec = recallAt10(lexIds, truth);
                    double aRec = recallAt10(hybIds, truth);
                    beforeRecallSum += bRec;
                    beforeMrrSum += mrrAt10(lexIds, truth);
                    if (bRec > 0) beforeHits++;
                    afterRecallSum += aRec;
                    afterMrrSum += mrrAt10(hybIds, truth);
                    if (aRec > 0) afterHits++;
                }
            }
        }

        int numQueries = EVAL_QUERIES.size();
        double beforeRecall = beforeRecallSum / numQueries;
        double beforeMrr = beforeMrrSum / numQueries;
        double afterRecall = afterRecallSum / numQueries;
        double afterMrr = afterMrrSum / numQueries;

        assertThat(afterRecall).isGreaterThanOrEqualTo(0.95);
        assertThat(afterRecall).isGreaterThan(beforeRecall);
        assertThat(afterMrr).isGreaterThan(beforeMrr);
        WIREMOCK.verify(postRequestedFor(urlPathEqualTo("/models/gemini-embedding-2:embedContent"))
                .withHeader("x-goog-api-key", equalTo("test-embed-key"))
                .withRequestBody(matchingJsonPath("$.taskType", equalTo("RETRIEVAL_QUERY")))
                .withRequestBody(matchingJsonPath("$.outputDimensionality", equalTo("768"))));

        String sampleVec = buildClusterVector(0, 0.0f).toPgVectorLiteral();
        List<String> hnswPlan = jdbcClient.sql("""
                EXPLAIN (ANALYZE, BUFFERS)
                SELECT id, title
                FROM papers
                WHERE merged_into_id IS NULL
                  AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')
                  AND embedding IS NOT NULL
                  AND domain_profile = 'CS_AI'
                ORDER BY (embedding::halfvec(768)) <=> CAST(:qVec AS halfvec(768)) ASC
                LIMIT 50
                """)
                .param("qVec", sampleVec)
                .query(String.class)
                .list();
        String joinedPlan = String.join("\n", hnswPlan);
        System.out.printf(
                "[EXP-07] rows=2000 queries=%d | BEFORE(tsvector): Recall@10=%.3f MRR@10=%.3f hit=%d/%d p50=%.2fms p95=%.2fms | AFTER(halfvec HNSW+RRF): Recall@10=%.3f MRR@10=%.3f hit=%d/%d p50=%.2fms p95=%.2fms%n",
                numQueries, beforeRecall, beforeMrr, beforeHits, numQueries, percentile(beforeLatenciesMs, 50), percentile(beforeLatenciesMs, 95),
                afterRecall, afterMrr, afterHits, numQueries, percentile(afterLatenciesMs, 50), percentile(afterLatenciesMs, 95)
        );
        System.out.println("[EXP-07 HNSW EXPLAIN]\n" + joinedPlan);
        assertThat(joinedPlan).contains("idx_papers_peer_reviewed_halfvec_hnsw");
    }

    @Test
    void relaxedOrderIterativeScanRecoversResultsUnderLowSelectivityFilter() throws Exception {
        String targetVec = buildClusterVector(0, 0.0f).toPgVectorLiteral();
        String sql = """
                INSERT INTO papers (
                    title, abstract_text, published_date, published_year, venue_raw, venue_tier,
                    categories, has_code, is_open_access, citation_count, influential_citation_count,
                    citation_acceleration, domain_profile, document_type, review_status, fwci,
                    cited_by_percentile, topics, embedding, embedding_model
                ) VALUES (
                    ?, ?, make_date(?, 6, 1), ?, 'NeurIPS', 'TOP_CONF', ARRAY['cs.CL'], ?, TRUE,
                    50, 10, 2.0, 'CS_AI', 'CONFERENCE_MAIN', 'VERIFIED_HIGH', 2.0, 75,
                    ARRAY['IterativeScan'], CAST(? AS vector), 'gemini-embedding-2'
                )
                """;
        // 150 closer non-matching peer-reviewed distractors (exceeds default HNSW ef_search=40)
        List<Object[]> rows = new ArrayList<>(160);
        for (int i = 0; i < 150; i++) {
            rows.add(new Object[]{
                    "Older NonCode Paper " + i, "No code baseline.", 2020, 2020, false,
                    buildClusterVector(0, 0.0001f * (i % 5)).toPgVectorLiteral()
            });
        }
        // 10 matching rare-slice peer-reviewed papers slightly farther in cosine distance
        for (int i = 0; i < 10; i++) {
            rows.add(new Object[]{
                    "OpenCode Sparse Memory " + i, "Dynamic eviction routing.", 2025, 2025, true,
                    buildClusterVector(0, 0.08f + i * 0.005f).toPgVectorLiteral()
            });
        }
        jdbcTemplate.batchUpdate(sql, rows, 80, (PreparedStatement ps, Object[] r) -> {
            ps.setString(1, (String) r[0]);
            ps.setString(2, (String) r[1]);
            ps.setInt(3, (Integer) r[2]);
            ps.setShort(4, ((Integer) r[3]).shortValue());
            ps.setBoolean(5, (Boolean) r[4]);
            ps.setString(6, (String) r[5]);
        });
        jdbcTemplate.execute("ANALYZE papers");
        stubEmbeddingResponse(buildClusterVector(0, 0.0f));

        String body = mockMvc.perform(get("/api/v1/papers")
                        .param("query", "sub-quadratic long-context memory")
                        .param("domainProfile", "CS_AI")
                        .param("hasCode", "true")
                        .param("yearFrom", "2025")
                        .param("hybrid", "true")
                        .param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.searchMode").value("HYBRID_RRF"))
                .andReturn().getResponse().getContentAsString();
        JsonNode items = objectMapper.readTree(body).path("items");
        assertThat(items.size()).isEqualTo(10);
    }

    @Test
    void fallsBackToLexicalSearchWhenEmbeddingApiReturns429() throws Exception {
        WIREMOCK.stubFor(post(urlPathEqualTo("/models/gemini-embedding-2:embedContent"))
                .willReturn(aResponse().withStatus(429)));

        mockMvc.perform(get("/api/v1/papers")
                        .param("query", "benchmark")
                        .param("domainProfile", "CS_AI")
                        .param("hybrid", "true")
                        .param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.searchMode").value("LEXICAL_FALLBACK"))
                .andExpect(jsonPath("$.items").isArray());
    }

    private void stubEmbeddingResponse(EmbeddingVector vector) {
        String jsonValues = IntStream.range(0, vector.dimensions())
                .mapToObj(i -> Float.toString(vector.values()[i]))
                .collect(Collectors.joining(","));
        WIREMOCK.stubFor(post(urlPathEqualTo("/models/gemini-embedding-2:embedContent"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"embedding\":{\"values\":[" + jsonValues + "]}}")));
    }

    private EmbeddingVector buildClusterVector(int clusterId, float jitter) {
        float[] v = new float[EmbeddingVector.EXPECTED_DIMENSIONS];
        int base = clusterId * 64;
        for (int i = 0; i < 16; i++) {
            v[base + i] = 1.0f + (i % 3) * jitter;
        }
        return new EmbeddingVector(v);
    }

    private EmbeddingVector buildBasisVector(int dim, float secondary) {
        float[] v = new float[EmbeddingVector.EXPECTED_DIMENSIONS];
        v[dim] = 1.0f;
        v[(dim + 1) % EmbeddingVector.EXPECTED_DIMENSIONS] = 0.05f + secondary;
        return new EmbeddingVector(v);
    }

    private List<Long> extractIds(String jsonBody) throws Exception {
        JsonNode items = objectMapper.readTree(jsonBody).path("items");
        List<Long> ids = new ArrayList<>();
        for (JsonNode item : items) {
            ids.add(item.get("paperId").asLong());
        }
        return ids;
    }

    private double recallAt10(List<Long> returned, Set<Long> truth) {
        Set<Long> matched = new HashSet<>(returned.subList(0, Math.min(10, returned.size())));
        matched.retainAll(truth);
        return (double) matched.size() / truth.size();
    }

    private double mrrAt10(List<Long> returned, Set<Long> truth) {
        int limit = Math.min(10, returned.size());
        for (int i = 0; i < limit; i++) {
            if (truth.contains(returned.get(i))) {
                return 1.0 / (i + 1);
            }
        }
        return 0.0;
    }

    private double percentile(List<Double> values, int p) {
        double[] sorted = values.stream().mapToDouble(Double::doubleValue).sorted().toArray();
        if (sorted.length == 0) {
            return 0.0;
        }
        int idx = (int) Math.ceil((p / 100.0) * sorted.length) - 1;
        return sorted[Math.max(0, Math.min(idx, sorted.length - 1))];
    }
}
