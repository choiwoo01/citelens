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
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
    PaperImportAndSsrfIntegrationTest(MockMvc mockMvc, JdbcClient jdbcClient, StringRedisTemplate redisTemplate) {
        this.mockMvc = mockMvc;
        this.jdbcClient = jdbcClient;
        this.redisTemplate = redisTemplate;
    }

    @BeforeEach
    void resetState() {
        WIREMOCK.resetAll();
        redisTemplate.delete("citelens:rl:openalex");
        redisTemplate.delete("citelens:rl:arxiv");
        Set<String> budgetKeys = redisTemplate.keys("citelens:budget:openalex:*");
        if (budgetKeys != null && !budgetKeys.isEmpty()) {
            redisTemplate.delete(budgetKeys);
        }
        jdbcClient.sql("TRUNCATE TABLE paper_authors, authors, paper_external_ids, citation_edges, papers RESTART IDENTITY CASCADE").update();
    }

    @Test
    void importsDoiWithAuthorsAndEmbeddingThenHandlesConcurrentRaceIdempotently() throws Exception {
        WIREMOCK.stubFor(get(urlPathEqualTo("/works"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json")
                        .withBody(openAlexDoiJson("W5555", "10.1038/s41586-021-03819-2", "article", "AlphaFold"))));
        stubEmbedding768();

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> f1 = pool.submit(() -> {
                start.await();
                return mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/papers/import")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"identifier\":\"10.1038/s41586-021-03819-2\",\"generateEmbedding\":true}"))
                        .andReturn().getResponse().getStatus();
            });
            Future<Integer> f2 = pool.submit(() -> {
                start.await();
                return mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/papers/import")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"identifier\":\"10.1038/S41586-021-03819-2\",\"generateEmbedding\":true}"))
                        .andReturn().getResponse().getStatus();
            });
            start.countDown();
            List<Integer> statuses = List.of(f1.get(), f2.get());
            assertThat(statuses).containsExactlyInAnyOrder(201, 200);
        } finally {
            pool.shutdownNow();
        }
        assertThat(jdbcClient.sql("SELECT COUNT(*) FROM papers").query(Integer.class).single()).isEqualTo(1);
        assertThat(jdbcClient.sql("SELECT COUNT(*) FROM paper_authors").query(Integer.class).single()).isEqualTo(2);

        // Re-import returns 200 created=false with 0 additional OpenAlex calls
        int callsBefore = WIREMOCK.countRequestsMatching(getRequestedFor(urlPathEqualTo("/works")).build()).getCount();
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/papers/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"10.1038/s41586-021-03819-2\",\"generateEmbedding\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(false));
        assertThat(WIREMOCK.countRequestsMatching(getRequestedFor(urlPathEqualTo("/works")).build()).getCount())
                .isEqualTo(callsBefore);
    }

    @Test
    void rejectsNoiseFilterInjectionArxivErrorsAndSsrfAndFallsBackToAtom() throws Exception {
        // EXCLUDED_NOISE returns 422 UNPROCESSABLE_ENTITY
        WIREMOCK.stubFor(get(urlPathEqualTo("/works"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json")
                        .withBody(openAlexDoiJson("W9991", "10.1000/paratext-noise", "paratext", "Front Matter"))));
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/papers/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"10.1000/paratext-noise\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("UNPROCESSABLE_ENTITY"));

        // OpenAlex filter delimiter injection blocked before HTTP
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/papers/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"10.1000/a|10.1000/b\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/papers/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"https://doi.org/10.1000/a%7C10.1000/b\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("SSRF_BLOCKED"));

        // arXiv fallback + XXE + error entry rejection
        WIREMOCK.stubFor(get(urlPathEqualTo("/works"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json")
                        .withBody("{\"results\":[]}")));
        WIREMOCK.stubFor(get(urlPathEqualTo("/api/query"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/atom+xml")
                        .withBody("""
                                <feed xmlns="http://www.w3.org/2005/Atom">
                                  <entry><id>http://arxiv.org/abs/2501.00001v1</id><published>2025-01-01T00:00:00Z</published>
                                  <title>Fresh ArXiv Preprint</title><summary>New preprint.</summary><category term="cs.LG"/></entry>
                                </feed>
                                """)));
        WIREMOCK.stubFor(post(urlPathMatching("/models/.*:embedContent")).willReturn(aResponse().withStatus(500)));
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/papers/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"2501.00001\",\"generateEmbedding\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.embeddingGenerated").value(false));

        ArxivAtomDraftParser parser = new ArxivAtomDraftParser();
        assertThat(parser.parse("<!DOCTYPE foo [<!ENTITY xxe SYSTEM \"file:///etc/passwd\">]><feed><entry><title>&xxe;</title></entry></feed>", "2501.00002")).isEmpty();
        assertThat(parser.parse("<feed><entry><id>http://arxiv.org/api/errors#incorrect_id</id><title>Error</title></entry></feed>", "2501.00003")).isEmpty();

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
    void ssrfSafeHttpClientHandlesValidHopBlocksMetadataMissingLocationLoopAndOversize() throws Exception {
        SsrfSafeHttpClient client = new SsrfSafeHttpClient();
        InetAddress fakePublic = InetAddress.getByName("93.184.216.34");
        String base = "http://localhost:" + WIREMOCK.port();

        WIREMOCK.stubFor(get(urlPathEqualTo("/hop-ok")).willReturn(aResponse().withStatus(302).withHeader("Location", "/target-ok")));
        WIREMOCK.stubFor(get(urlPathEqualTo("/target-ok")).willReturn(aResponse().withStatus(200).withBody("ok")));
        assertThat(new String(client.fetchWithPolicy(
                URI.create(base + "/hop-ok"), 1024, 2, Set.of("localhost"), true, h -> new InetAddress[]{fakePublic}))).isEqualTo("ok");

        WIREMOCK.stubFor(get(urlPathEqualTo("/no-loc")).willReturn(aResponse().withStatus(307)));
        assertThatThrownBy(() -> client.fetchWithPolicy(
                URI.create(base + "/no-loc"), 1024, 2, Set.of("localhost"), true, h -> new InetAddress[]{fakePublic}))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode()).isEqualTo(ErrorCode.SSRF_BLOCKED));

        WIREMOCK.stubFor(get(urlPathEqualTo("/hop-metadata"))
                .willReturn(aResponse().withStatus(302).withHeader("Location", "http://169.254.169.254/latest/meta-data")));
        assertThatThrownBy(() -> client.fetchWithPolicy(
                URI.create(base + "/hop-metadata"), 1024, 2, Set.of("localhost"), true, h -> new InetAddress[]{fakePublic}))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode()).isEqualTo(ErrorCode.SSRF_BLOCKED));

        WIREMOCK.stubFor(get(urlPathEqualTo("/loop")).willReturn(aResponse().withStatus(302).withHeader("Location", "/loop")));
        assertThatThrownBy(() -> client.fetchWithPolicy(
                URI.create(base + "/loop"), 1024, 2, Set.of("localhost"), true, h -> new InetAddress[]{fakePublic}))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode()).isEqualTo(ErrorCode.SSRF_BLOCKED));

        WIREMOCK.stubFor(get(urlPathEqualTo("/big")).willReturn(aResponse().withStatus(200).withBody("x".repeat(4096))));
        assertThatThrownBy(() -> client.fetchWithPolicy(
                URI.create(base + "/big"), 1024, 2, Set.of("localhost"), true, h -> new InetAddress[]{fakePublic}))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode()).isEqualTo(ErrorCode.UNPROCESSABLE_ENTITY));

        // F-20: default port (-1, 80, 443) with allowHttp=true must NOT throw IllegalArgumentException (duplicate port in Set.of)
        InetAddress privateIp = InetAddress.getByName("127.0.0.1");
        assertThatThrownBy(() -> client.fetchWithPolicy(
                URI.create("http://doi.org/10.1000/a"), 1024, 2, Set.of("doi.org"), true, h -> new InetAddress[]{privateIp}))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode()).isEqualTo(ErrorCode.SSRF_BLOCKED));
    }

    private String openAlexDoiJson(String oaId, String doi, String type, String title) {
        return """
                {"results":[{"id":"https://openalex.org/%s","doi":"https://doi.org/%s","title":"%s","type":"%s",
                "publication_date":"2021-07-15","publication_year":2021,"cited_by_count":25000,
                "primary_location":{"version":"publishedVersion","is_published":true,"source":{"display_name":"Nature","type":"journal","is_core":true}},
                "open_access":{"is_oa":true,"oa_url":"https://www.nature.com/a.pdf"},
                "authorships":[
                  {"author":{"id":"https://openalex.org/A101","display_name":"John Jumper","orcid":"https://orcid.org/0000-0001-0000-0001"},"is_corresponding":true},
                  {"author":{"id":"https://openalex.org/A102","display_name":"Demis Hassabis"},"is_corresponding":false}
                ],"referenced_works":[]}]}
                """.formatted(oaId, doi, title, type);
    }

    private void stubEmbedding768() {
        String vals = IntStream.range(0, 768).mapToObj(i -> i == 0 ? "1.0" : "0.0").collect(Collectors.joining(","));
        WIREMOCK.stubFor(post(urlPathMatching("/models/.*:embedContent"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json")
                        .withBody("{\"embedding\":{\"values\":[" + vals + "]}}")));
    }
}
