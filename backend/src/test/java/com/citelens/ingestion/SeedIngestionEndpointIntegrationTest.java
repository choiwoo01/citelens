package com.citelens.ingestion;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.citelens.ingestion.adapter.in.cli.SeedIngestionCliRunner;
import com.citelens.ingestion.adapter.in.web.SeedIngestionController;
import com.citelens.ingestion.application.port.in.IngestSeedCorpusUseCase;
import com.citelens.ingestion.domain.IngestionSummary;
import com.citelens.ingestion.domain.SeedCatalog;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.support.AbstractIntegrationTest;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class SeedIngestionEndpointIntegrationTest extends AbstractIntegrationTest {

    static final WireMockServer WIREMOCK = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());

    static {
        WIREMOCK.start();
    }

    @DynamicPropertySource
    static void overrideExternalSources(DynamicPropertyRegistry registry) {
        registry.add("citelens.academic.openalex.base-url", WIREMOCK::baseUrl);
        registry.add("citelens.academic.openalex.mailto", () -> "seed-test@example.com");
        registry.add("citelens.academic.openalex.api-key", () -> "dummy-key");
        registry.add("citelens.ingestion.manual-trigger-enabled", () -> "true");
    }

    @AfterAll
    static void stopWireMock() {
        WIREMOCK.stop();
    }

    private final MockMvc mockMvc;
    private final SeedCatalog seedCatalog;
    private final IngestSeedCorpusUseCase ingestUseCase;
    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;

    @Autowired
    SeedIngestionEndpointIntegrationTest(
            MockMvc mockMvc,
            SeedCatalog seedCatalog,
            IngestSeedCorpusUseCase ingestUseCase,
            JdbcTemplate jdbcTemplate,
            StringRedisTemplate redisTemplate
    ) {
        this.mockMvc = mockMvc;
        this.seedCatalog = seedCatalog;
        this.ingestUseCase = ingestUseCase;
        this.jdbcTemplate = jdbcTemplate;
        this.redisTemplate = redisTemplate;
    }

    @BeforeEach
    void resetState() {
        WIREMOCK.resetAll();
        redisTemplate.delete("citelens:rl:openalex");
        jdbcTemplate.execute("TRUNCATE TABLE outbox_events, analysis_jobs, paper_lenses, citation_edges, paper_external_ids, papers RESTART IDENTITY CASCADE");
    }

    @Test
    void seedCatalogLoadsAllSixtyPapersAcrossFourDomains() {
        assertThat(seedCatalog.totalSeeds()).isEqualTo(60);
        assertThat(seedCatalog.availableDomains()).containsExactly(
                "llm_rag_agent", "vision_diffusion", "graph_ir", "ml_systems"
        );
        SeedCatalog.ResolvedSeeds resolved = seedCatalog.resolve(List.of("llm_rag_agent"), 5);
        assertThat(resolved.arxivIds()).startsWith("1706.03762", "2005.11401").hasSize(5);
        assertThatThrownBy(() -> seedCatalog.resolve(List.of("unknown_domain"), 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unknown seed domain");
    }

    @Test
    void postAdminIngestSeedFetchesFromOpenAlexAndPersistsPapers() throws Exception {
        WIREMOCK.stubFor(get(urlPathEqualTo("/works"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "results": [
                                    {
                                      "id": "https://openalex.org/W1706",
                                      "doi": "https://doi.org/10.48550/arXiv.1706.03762",
                                      "title": "Attention Is All You Need",
                                      "type": "article",
                                      "publication_date": "2017-06-12",
                                      "publication_year": 2017,
                                      "cited_by_count": 120000,
                                      "fwci": 42.5,
                                      "primary_topic": {
                                        "display_name": "Transformer Models",
                                        "subfield": {"display_name": "Artificial Intelligence"},
                                        "field": {"display_name": "Computer Science"},
                                        "domain": {"display_name": "Physical Sciences"}
                                      },
                                      "locations": [
                                        {"version": "publishedVersion", "is_published": true, "source": {"display_name": "NeurIPS", "type": "conference", "is_core": true}}
                                      ],
                                      "open_access": {"is_oa": true, "oa_url": "https://arxiv.org/pdf/1706.03762.pdf"},
                                      "referenced_works": []
                                    },
                                    {
                                      "id": "https://openalex.org/W2005",
                                      "doi": "https://doi.org/10.48550/arXiv.2005.11401",
                                      "title": "Retrieval-Augmented Generation for Knowledge-Intensive NLP Tasks",
                                      "type": "article",
                                      "publication_date": "2020-05-22",
                                      "publication_year": 2020,
                                      "cited_by_count": 9000,
                                      "fwci": 18.2,
                                      "primary_topic": {
                                        "display_name": "Retrieval Augmented Generation",
                                        "subfield": {"display_name": "Artificial Intelligence"},
                                        "field": {"display_name": "Computer Science"},
                                        "domain": {"display_name": "Physical Sciences"}
                                      },
                                      "locations": [
                                        {"version": "publishedVersion", "is_published": true, "source": {"display_name": "NeurIPS", "type": "conference", "is_core": true}}
                                      ],
                                      "open_access": {"is_oa": true, "oa_url": "https://arxiv.org/pdf/2005.11401.pdf"},
                                      "referenced_works": []
                                    }
                                  ]
                                }
                                """)));

        mockMvc.perform(post("/api/v1/admin/ingest/seed")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"domains\":[\"llm_rag_agent\"],\"limit\":2,\"maxHops\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seedCount").value(2))
                .andExpect(jsonPath("$.papersProcessed").value(2))
                .andExpect(jsonPath("$.papersUpserted").value(2))
                .andExpect(jsonPath("$.domainsUsed[0]").value("llm_rag_agent"));

        WIREMOCK.verify(1, getRequestedFor(urlPathEqualTo("/works"))
                .withQueryParam("filter", containing("10.48550/arXiv.1706.03762"))
                .withQueryParam("filter", containing("10.48550/arXiv.2005.11401")));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/papers")
                        .param("query", "Attention")
                        .param("domainProfile", "CS_AI"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].title").value("Attention Is All You Need"));
    }

    @Test
    void postAdminIngestSeedRejectsUnknownDomainWithRfc7807() throws Exception {
        mockMvc.perform(post("/api/v1/admin/ingest/seed")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"domains\":[\"nonexistent\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errorCode").value("INVALID_FILTER_AST"));
    }

    @Test
    void postAdminIngestSeedReturns403WhenManualTriggerDisabled() {
        CiteLensRuntimeProperties disabledProps = new CiteLensRuntimeProperties(
                null, null, null, null, null, null,
                new CiteLensRuntimeProperties.Ingestion(false)
        );
        SeedIngestionController controller = new SeedIngestionController(ingestUseCase, seedCatalog, disabledProps);
        assertThatThrownBy(() -> controller.ingestSeed(null))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    void cliRunnerExecutesSeedCatalogViaUseCase() {
        AtomicReference<IngestSeedCorpusUseCase.Command> captured = new AtomicReference<>();
        IngestSeedCorpusUseCase stubUseCase = cmd -> {
            captured.set(cmd);
            return new IngestionSummary(cmd.seedArxivIds().size(), cmd.seedArxivIds().size(), 0, 12L);
        };
        SeedIngestionCliRunner runner = new SeedIngestionCliRunner(stubUseCase, seedCatalog);
        runner.run(new DefaultApplicationArguments(
                "--citelens.cli.seed-domains=llm_rag_agent",
                "--citelens.cli.seed-limit=2",
                "--citelens.cli.seed-hops=0",
                "--citelens.cli.seed-max-refs=5"
        ));

        IngestSeedCorpusUseCase.Command cmd = captured.get();
        assertThat(cmd).isNotNull();
        assertThat(cmd.seedArxivIds()).containsExactly("1706.03762", "2005.11401");
        assertThat(cmd.maxHops()).isZero();
        assertThat(cmd.maxRefsPerPaper()).isEqualTo(5);
    }
}
