package com.citelens.paper;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.citelens.paper.domain.EmbeddingVector;
import com.citelens.support.AbstractIntegrationTest;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@AutoConfigureMockMvc
class PaperEmbeddingBackfillIntegrationTest extends AbstractIntegrationTest {

    static final WireMockServer WIREMOCK = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());

    static {
        WIREMOCK.start();
    }

    @DynamicPropertySource
    static void overrideGemini(DynamicPropertyRegistry registry) {
        registry.add("citelens.llm.gemini.base-url", WIREMOCK::baseUrl);
        registry.add("citelens.llm.gemini.api-key", () -> "test-backfill-key");
        registry.add("citelens.llm.gemini.embedding-model", () -> "gemini-embedding-2");
        registry.add("citelens.llm.gemini.embedding-dimensions", () -> "768");
        registry.add("citelens.ingestion.manual-trigger-enabled", () -> "true");
    }

    @AfterAll
    static void stopWireMock() {
        WIREMOCK.stop();
    }

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    PaperEmbeddingBackfillIntegrationTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void resetDb() {
        WIREMOCK.resetAll();
        jdbcTemplate.execute("TRUNCATE TABLE outbox_events, analysis_jobs, paper_lenses, citation_edges, paper_external_ids, papers RESTART IDENTITY CASCADE");
        jdbcTemplate.update("""
                INSERT INTO papers (title, abstract_text, published_date, published_year, venue_tier, review_status, domain_profile)
                VALUES ('Linear Sequence Modeling', 'State space formulation for long sequences.', '2023-12-01', 2023, 'TOP_CONF', 'VERIFIED_HIGH', 'CS_AI')
                """);
    }

    @Test
    void backfillsMissingEmbeddingsAndEnablesHybridSearch() throws Exception {
        String valuesJson = IntStream.range(0, EmbeddingVector.EXPECTED_DIMENSIONS)
                .mapToObj(i -> i == 0 ? "1.0" : "0.0")
                .collect(Collectors.joining(","));
        WIREMOCK.stubFor(post(urlPathEqualTo("/models/gemini-embedding-2:embedContent"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"embedding\":{\"values\":[" + valuesJson + "]}}")));

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/admin/embeddings/backfill")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"limit\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scanned").value(1))
                .andExpect(jsonPath("$.embedded").value(1))
                .andExpect(jsonPath("$.failed").value(0))
                .andExpect(jsonPath("$.remainingWithoutEmbedding").value(0))
                .andExpect(jsonPath("$.modelName").value("gemini-embedding-2"));

        WIREMOCK.verify(postRequestedFor(urlPathEqualTo("/models/gemini-embedding-2:embedContent"))
                .withHeader("x-goog-api-key", equalTo("test-backfill-key"))
                .withRequestBody(matchingJsonPath("$.taskType", equalTo("RETRIEVAL_DOCUMENT"))));

        mockMvc.perform(get("/api/v1/papers")
                        .param("query", "sub-quadratic memory")
                        .param("domainProfile", "CS_AI")
                        .param("hybrid", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.searchMode").value("HYBRID_RRF"))
                .andExpect(jsonPath("$.items[0].title").value("Linear Sequence Modeling"));

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/admin/embeddings/backfill")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"limit\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
    }
}
