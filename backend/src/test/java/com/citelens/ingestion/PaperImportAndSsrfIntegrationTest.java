package com.citelens.ingestion;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.citelens.ingestion.adapter.out.external.ArxivAtomDraftParser;
import com.citelens.ingestion.adapter.out.external.SsrfSafeHttpClient;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.support.AbstractIntegrationTest;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.net.InetAddress;
import java.net.URI;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@AutoConfigureMockMvc
class PaperImportAndSsrfIntegrationTest extends AbstractIntegrationTest {
    static final WireMockServer WIREMOCK = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());

    static {
        WIREMOCK.start();
    }

    @DynamicPropertySource
    static void overrideSources(DynamicPropertyRegistry registry) {
        registry.add("citelens.academic.openalex.base-url", WIREMOCK::baseUrl);
        registry.add("citelens.academic.openalex.mailto", () -> "import-test@example.com");
        registry.add("citelens.academic.openalex.api-key", () -> "dummy-key");
        registry.add("citelens.academic.arxiv.base-url", WIREMOCK::baseUrl);
        registry.add("citelens.llm.gemini.base-url", WIREMOCK::baseUrl);
        registry.add("citelens.llm.gemini.api-key", () -> "dummy-gemini-key");
    }

    @AfterAll
    static void stopWireMock() {
        WIREMOCK.stop();
    }

    private final MockMvc mockMvc;
    private final JdbcClient jdbcClient;
    private final StringRedisTemplate redisTemplate;

    @Autowired
    PaperImportAndSsrfIntegrationTest(
            MockMvc mockMvc, JdbcClient jdbcClient, StringRedisTemplate redisTemplate
    ) {
        this.mockMvc = mockMvc;
        this.jdbcClient = jdbcClient;
        this.redisTemplate = redisTemplate;
    }

    @BeforeEach
    void resetState() {
        WIREMOCK.resetAll();
        redisTemplate.delete("citelens:rl:openalex");
        redisTemplate.delete("citelens:rl:arxiv");
        jdbcClient.sql("TRUNCATE TABLE paper_authors, authors, paper_external_ids, citation_edges, papers RESTART IDENTITY CASCADE").update();
    }

    @Test
    void importsDoiWithAuthorsAndEmbeddingThenReturns200Idempotently() throws Exception {
        WIREMOCK.stubFor(get(urlPathEqualTo("/works"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "results": [{
                                    "id": "https://openalex.org/W5555",
                                    "doi": "https://doi.org/10.1038/s41586-021-03819-2",
                                    "title": "Highly accurate protein structure prediction",
                                    "type": "article",
                                    "publication_date": "2021-07-15",
                                    "publication_year": 2021,
                                    "cited_by_count": 25000,
                                    "primary_location": {"version": "publishedVersion", "is_published": true, "source": {"display_name": "Nature", "type": "journal", "is_core": true}},
                                    "open_access": {"is_oa": true, "oa_url": "https://www.nature.com/articles/s41586-021-03819-2.pdf"},
                                    "authorships": [
                                      {"author": {"id": "https://openalex.org/A101", "display_name": "John Jumper", "orcid": "https://orcid.org/0000-0001-0000-0001"}, "is_corresponding": true},
                                      {"author": {"id": "https://openalex.org/A102", "display_name": "Demis Hassabis"}, "is_corresponding": false}
                                    ],
                                    "referenced_works": []
                                  }]
                                }
                                """)));
        stubEmbedding768();

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/papers/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"10.1038/s41586-021-03819-2\",\"generateEmbedding\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.created").value(true))
                .andExpect(jsonPath("$.identifierType").value("DOI"))
                .andExpect(jsonPath("$.authorsCount").value(2))
                .andExpect(jsonPath("$.embeddingGenerated").value(true));

        // Re-import returns 200 created=false with 0 extra OpenAlex calls
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/papers/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"10.1038/S41586-021-03819-2\",\"generateEmbedding\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(false))
                .andExpect(jsonPath("$.embeddingGenerated").value(true));
        WIREMOCK.verify(1, getRequestedFor(urlPathEqualTo("/works")));
    }

    @Test
    void fallsBackToArxivAtomXmlHandlesMissingAndBlocksNoiseAndSsrf() throws Exception {
        WIREMOCK.stubFor(get(urlPathEqualTo("/works"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json")
                        .withBody("{\"results\":[]}")));
        WIREMOCK.stubFor(get(urlPathEqualTo("/api/query"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/atom+xml")
                        .withBody("""
                                <feed xmlns="http://www.w3.org/2005/Atom">
                                  <entry>
                                    <id>http://arxiv.org/abs/2501.00001v1</id>
                                    <published>2025-01-01T00:00:00Z</published>
                                    <title>Fresh ArXiv Preprint</title>
                                    <summary>Brand new preprint not yet in OpenAlex.</summary>
                                    <category term="cs.LG"/>
                                  </entry>
                                </feed>
                                """)));
        WIREMOCK.stubFor(post(urlPathMatching("/models/.*:embedContent"))
                .willReturn(aResponse().withStatus(500)));

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/papers/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"2501.00001\",\"generateEmbedding\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.identifierType").value("ARXIV"))
                .andExpect(jsonPath("$.reviewStatus").value("PREPRINT"))
                .andExpect(jsonPath("$.embeddingGenerated").value(false));

        // XXE payload rejected cleanly by ArxivAtomDraftParser
        String xxe = "<!DOCTYPE foo [<!ENTITY xxe SYSTEM \"file:///etc/passwd\">]><feed><entry><title>&xxe;</title></entry></feed>";
        assertThat(new ArxivAtomDraftParser().parse(xxe, "2501.00002")).isEmpty();

        // Unknown DOI -> 404
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/papers/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"10.1000/does-not-exist\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PAPER_NOT_FOUND"));

        // SSRF attacks blocked with 422 SSRF_BLOCKED
        for (String evil : new String[]{
                "http://169.254.169.254/latest/meta-data",
                "http://127.0.0.1:8080/actuator/env",
                "file:///etc/passwd",
                "https://evil.example.com/10.1000/abc"
        }) {
            mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/papers/import")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"identifier\":\"" + evil + "\"}"))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.errorCode").value("SSRF_BLOCKED"));
        }
    }

    @Test
    void ssrfSafeHttpClientBlocksMetadataRedirectHopLimitAndOversizedBody() throws Exception {
        SsrfSafeHttpClient client = new SsrfSafeHttpClient();
        InetAddress fakePublic = InetAddress.getByName("93.184.216.34");
        String wireMockHost = "safe-test.local";

        // 1) Redirect to metadata IP blocked BEFORE sending second request
        WIREMOCK.stubFor(get(urlPathEqualTo("/hop-metadata"))
                .willReturn(aResponse().withStatus(302).withHeader("Location", "http://169.254.169.254/latest/meta-data")));
        assertThatThrownBy(() -> client.fetchWithPolicy(
                URI.create("http://localhost:" + WIREMOCK.port() + "/hop-metadata"),
                1024, 2, Set.of("localhost", wireMockHost), true, h -> new InetAddress[]{fakePublic}))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode()).isEqualTo(ErrorCode.SSRF_BLOCKED));

        // 2) Redirect loop (>2 hops) blocked
        WIREMOCK.stubFor(get(urlPathEqualTo("/loop"))
                .willReturn(aResponse().withStatus(302).withHeader("Location", "/loop")));
        assertThatThrownBy(() -> client.fetchWithPolicy(
                URI.create("http://localhost:" + WIREMOCK.port() + "/loop"),
                1024, 2, Set.of("localhost"), true, h -> new InetAddress[]{fakePublic}))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode()).isEqualTo(ErrorCode.SSRF_BLOCKED));

        // 3) Oversized body aborted once exceeding maxBytes
        WIREMOCK.stubFor(get(urlPathEqualTo("/big"))
                .willReturn(aResponse().withStatus(200).withBody("x".repeat(4096))));
        assertThatThrownBy(() -> client.fetchWithPolicy(
                URI.create("http://localhost:" + WIREMOCK.port() + "/big"),
                1024, 2, Set.of("localhost"), true, h -> new InetAddress[]{fakePublic}))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode()).isEqualTo(ErrorCode.UNPROCESSABLE_ENTITY));
    }

    private void stubEmbedding768() {
        String vals = IntStream.range(0, 768).mapToObj(i -> i == 0 ? "1.0" : "0.0").collect(Collectors.joining(","));
        WIREMOCK.stubFor(post(urlPathMatching("/models/.*:embedContent"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json")
                        .withBody("{\"embedding\":{\"values\":[" + vals + "]}}")));
    }
}
