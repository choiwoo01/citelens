package com.citelens.ingestion;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.citelens.ingestion.application.port.in.EnrichCitationContextsUseCase;
import com.citelens.shared.domain.PaperId;
import com.citelens.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class SemanticScholarCitationContextIntegrationTest extends AbstractIntegrationTest {

    static final WireMockServer WIREMOCK = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());

    static {
        WIREMOCK.start();
    }

    @DynamicPropertySource
    static void overrideS2(DynamicPropertyRegistry registry) {
        registry.add("citelens.academic.s2.enabled", () -> "true");
        registry.add("citelens.academic.s2.base-url", WIREMOCK::baseUrl);
        registry.add("citelens.academic.s2.api-key", () -> "test-s2-context-key");
        registry.add("citelens.academic.s2.min-interval-ms", () -> "100");
    }

    @AfterAll
    static void stopWireMock() {
        WIREMOCK.stop();
    }

    private final EnrichCitationContextsUseCase enrichUseCase;
    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    SemanticScholarCitationContextIntegrationTest(
            EnrichCitationContextsUseCase enrichUseCase,
            JdbcTemplate jdbcTemplate,
            StringRedisTemplate redisTemplate
    ) {
        this.enrichUseCase = enrichUseCase;
        this.jdbcTemplate = jdbcTemplate;
        this.redisTemplate = redisTemplate;
    }

    @BeforeEach
    void reset() {
        WIREMOCK.resetAll();
        redisTemplate.delete("citelens:rl:s2");
        jdbcTemplate.execute("TRUNCATE TABLE outbox_events, analysis_jobs, paper_lenses, citation_edges, paper_external_ids, papers RESTART IDENTITY CASCADE");
    }

    @Test
    void enrichesEscapedContextsBatchPeersNonDestructiveReenrichAndPartialFailure() throws Exception {
        long targetId = insertPaperWithIds("Target Paper", "s2-target", "10.1000/Target");
        long refId = insertPaperWithIds("Ref Paper", null, "10.1000/ref");
        long arxivIdPaper = insertPaperWithIds("Arxiv Paper", null, null);
        jdbcTemplate.update("INSERT INTO paper_external_ids (paper_id, id_type, external_id) VALUES (?, 'ARXIV', '2401.00001')", arxivIdPaper);
        long citerId = insertPaperWithIds("Citer Paper", "s2-citer", "10.1000/citer");
        jdbcTemplate.update("INSERT INTO citation_edges (citing_paper_id, cited_paper_id) VALUES (?, ?)", targetId, refId);
        jdbcTemplate.update("INSERT INTO citation_edges (citing_paper_id, cited_paper_id) VALUES (?, ?)", targetId, arxivIdPaper);
        jdbcTemplate.update("INSERT INTO citation_edges (citing_paper_id, cited_paper_id) VALUES (?, ?)", citerId, targetId);

        String escapedCtx = "However, \u0000\u0001" + "\\\"".repeat(320) + " \uD83D\uDE00";
        String refBody = objectMapper.writeValueAsString(Map.of("data", List.of(
                Map.of("intents", List.of("methodology"), "isInfluential", true,
                        "contexts", List.of(escapedCtx, "Second \"quoted\\snippet\"", "Third dropped"),
                        "citedPaper", Map.of("externalIds", Map.of("DOI", "10.1000/REF"))),
                Map.of("intents", List.of("background"), "isInfluential", false,
                        "contexts", List.of("We extend their architecture."),
                        "citedPaper", Map.of("externalIds", Map.of("ArXiv", "2401.00001"))),
                Map.of("intents", List.of("background"), "isInfluential", false,
                        "contexts", List.of("Self loop ignored"),
                        "citedPaper", Map.of("paperId", "s2-target"))
        )));
        WIREMOCK.stubFor(get(urlPathEqualTo("/graph/v1/paper/s2-target/references"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody(refBody)));
        WIREMOCK.stubFor(get(urlPathEqualTo("/graph/v1/paper/s2-target/citations"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody("""
                        {"data":[{
                          "intents":["result"],
                          "isInfluential":false,
                          "contexts":["These findings are consistent with Target Paper."],
                          "citingPaper":{"paperId":"s2-citer","externalIds":{"DOI":"10.1000/citer"}}
                        }]}
                        """)));

        var result = enrichUseCase.enrich(new PaperId(targetId));
        assertThat(result.fetchedCount()).isEqualTo(4);
        assertThat(result.edgesUpdated()).isEqualTo(3);
        assertThat(result.partialFailure()).isFalse();

        String refStance = jdbcTemplate.queryForObject(
                "SELECT citation_stance FROM citation_edges WHERE citing_paper_id = ? AND cited_paper_id = ?",
                String.class, targetId, refId);
        Integer refCtxLen = jdbcTemplate.queryForObject(
                "SELECT length(citation_contexts::text) FROM citation_edges WHERE citing_paper_id = ? AND cited_paper_id = ?",
                Integer.class, targetId, refId);
        String arxivStance = jdbcTemplate.queryForObject(
                "SELECT citation_stance FROM citation_edges WHERE citing_paper_id = ? AND cited_paper_id = ?",
                String.class, targetId, arxivIdPaper);
        assertThat(refStance).isEqualTo("CONTRASTING");
        assertThat(refCtxLen).isLessThanOrEqualTo(1_200);
        assertThat(arxivStance).isEqualTo("SUPPORTING");

        WIREMOCK.verify(1, getRequestedFor(urlPathEqualTo("/graph/v1/paper/s2-target/references"))
                .withHeader("x-api-key", equalTo("test-s2-context-key")));

        // Re-enrich with empty contexts + partial failure (200 + 429): must preserve CONTRASTING & snippets!
        WIREMOCK.stubFor(get(urlPathEqualTo("/graph/v1/paper/s2-target/references"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody("""
                        {"data":[{
                          "intents":[],
                          "isInfluential":false,
                          "contexts":[],
                          "citedPaper":{"externalIds":{"DOI":"10.1000/ref"}}
                        }]}
                        """)));
        WIREMOCK.stubFor(get(urlPathEqualTo("/graph/v1/paper/s2-target/citations")).willReturn(aResponse().withStatus(429)));
        var partial = enrichUseCase.enrich(new PaperId(targetId));
        assertThat(partial.partialFailure()).isTrue();
        assertThat(partial.edgesUpdated()).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT citation_stance FROM citation_edges WHERE citing_paper_id = ? AND cited_paper_id = ?",
                String.class, targetId, refId)).isEqualTo("CONTRASTING");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT jsonb_array_length(citation_contexts) FROM citation_edges WHERE citing_paper_id = ? AND cited_paper_id = ?",
                Integer.class, targetId, refId)).isGreaterThan(0);

        // Malformed JSON and data:null handled safely
        WIREMOCK.stubFor(get(urlPathEqualTo("/graph/v1/paper/s2-target/references"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody("{broken")));
        WIREMOCK.stubFor(get(urlPathEqualTo("/graph/v1/paper/s2-target/citations"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody("{\"data\":null}")));
        var malformed = enrichUseCase.enrich(new PaperId(targetId));
        assertThat(malformed.partialFailure()).isTrue();
        assertThat(malformed.edgesUpdated()).isZero();
    }

    private long insertPaperWithIds(String title, String s2Id, String doi) {
        long id = jdbcTemplate.queryForObject(
                "INSERT INTO papers (title, published_year, venue_tier, review_status) VALUES (?, 2024, 'TOP_CONF', 'VERIFIED_HIGH') RETURNING id",
                Long.class, title);
        if (s2Id != null) {
            jdbcTemplate.update("INSERT INTO paper_external_ids (paper_id, id_type, external_id) VALUES (?, 'S2', ?)", id, s2Id);
        }
        if (doi != null) {
            jdbcTemplate.update("INSERT INTO paper_external_ids (paper_id, id_type, external_id) VALUES (?, 'DOI', ?)", id, doi);
        }
        return id;
    }
}
