package com.citelens.ingestion;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.citelens.ingestion.adapter.out.external.SemanticScholarEnrichmentAdapter;
import com.citelens.ingestion.application.port.out.ExternalRateLimiterPort;
import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.ExternalIdType;
import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.paper.domain.PaperIntegrityMetadata;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.TrustSignals;
import com.citelens.paper.domain.VenueTier;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.support.AbstractIntegrationTest;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

class SemanticScholarEnrichmentIntegrationTest extends AbstractIntegrationTest {

    static final WireMockServer WIREMOCK = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());

    static {
        WIREMOCK.start();
    }

    @DynamicPropertySource
    static void overrideS2(DynamicPropertyRegistry registry) {
        registry.add("citelens.academic.s2.enabled", () -> "true");
        registry.add("citelens.academic.s2.base-url", WIREMOCK::baseUrl);
        registry.add("citelens.academic.s2.api-key", () -> "test-s2-key");
        registry.add("citelens.academic.s2.min-interval-ms", () -> "50");
    }

    @AfterAll
    static void stopWireMock() {
        WIREMOCK.stop();
    }

    private final SemanticScholarEnrichmentAdapter adapter;
    private final ExternalRateLimiterPort rateLimiter;
    private final StringRedisTemplate redisTemplate;

    @Autowired
    SemanticScholarEnrichmentIntegrationTest(
            SemanticScholarEnrichmentAdapter adapter,
            ExternalRateLimiterPort rateLimiter,
            StringRedisTemplate redisTemplate
    ) {
        this.adapter = adapter;
        this.rateLimiter = rateLimiter;
        this.redisTemplate = redisTemplate;
    }

    @BeforeEach
    void reset() {
        WIREMOCK.resetAll();
        redisTemplate.delete("citelens:rl:s2");
    }

    @Test
    void enrichesDraftsWithApiKeyHeaderHandlesNullEntryAndFillsMissingOaPdf() {
        WIREMOCK.stubFor(post(urlPathEqualTo("/graph/v1/paper/batch"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                [
                                  {
                                    "paperId": "s2-abc-123",
                                    "citationCount": 250,
                                    "influentialCitationCount": 42,
                                    "openAccessPdf": {"url": "https://example.org/oa/paper1.pdf"}
                                  },
                                  null
                                ]
                                """)));

        NormalizedPaperDraft first = draft("Paper With DOI", Map.of(ExternalIdType.DOI, "10.1000/s2.001"), 100, 5, null);
        NormalizedPaperDraft second = draft("Paper With ArXiv", Map.of(ExternalIdType.ARXIV, "2401.00001"), 20, 1, null);

        List<NormalizedPaperDraft> enriched = adapter.enrichBatch(List.of(first, second));
        assertThat(enriched).hasSize(2);

        NormalizedPaperDraft out1 = enriched.get(0);
        assertThat(out1.externalIds()).containsEntry(ExternalIdType.S2, "s2-abc-123");
        assertThat(out1.citationCount()).isEqualTo(250);
        assertThat(out1.influentialCitationCount()).isEqualTo(42);
        assertThat(out1.oaPdfUrl()).isEqualTo("https://example.org/oa/paper1.pdf");
        assertThat(out1.isOpenAccess()).isTrue();

        NormalizedPaperDraft out2 = enriched.get(1);
        assertThat(out2.externalIds()).doesNotContainKey(ExternalIdType.S2);
        assertThat(out2.citationCount()).isEqualTo(20);

        WIREMOCK.verify(1, postRequestedFor(urlPathEqualTo("/graph/v1/paper/batch"))
                .withQueryParam("fields", equalTo("paperId,citationCount,influentialCitationCount,openAccessPdf"))
                .withHeader("x-api-key", equalTo("test-s2-key"))
                .withHeader("User-Agent", equalTo("CiteLens/0.1"))
                .withRequestBody(matchingJsonPath("$.ids[0]", equalTo("DOI:10.1000/s2.001")))
                .withRequestBody(matchingJsonPath("$.ids[1]", equalTo("ARXIV:2401.00001"))));
    }

    @Test
    void degradesGracefullyOn429WithoutThrowing() {
        WIREMOCK.stubFor(post(urlPathEqualTo("/graph/v1/paper/batch"))
                .willReturn(aResponse().withStatus(429)));

        NormalizedPaperDraft input = draft("Rate Limited Paper", Map.of(ExternalIdType.DOI, "10.1000/s2.429"), 50, 3, null);
        List<NormalizedPaperDraft> out = adapter.enrichBatch(List.of(input));

        assertThat(out).hasSize(1);
        assertThat(out.get(0).title()).isEqualTo("Rate Limited Paper");
        assertThat(out.get(0).citationCount()).isEqualTo(50);
    }

    @Test
    void skipsHttpCallWhenApiKeyIsBlank() {
        CiteLensRuntimeProperties blankKeyProps = new CiteLensRuntimeProperties(
                null, null, null,
                new CiteLensRuntimeProperties.Academic(
                        new CiteLensRuntimeProperties.OpenAlex("https://api.openalex.org", "", "", BigDecimal.ONE, BigDecimal.ONE),
                        new CiteLensRuntimeProperties.SemanticScholar(true, WIREMOCK.baseUrl(), "   ", 50L),
                        new CiteLensRuntimeProperties.Arxiv("https://export.arxiv.org", "CiteLens/0.1"),
                        new CiteLensRuntimeProperties.Dblp(false, "https://dblp.org", 1500L),
                        new CiteLensRuntimeProperties.EuropePmc(false, "https://www.ebi.ac.uk/europepmc/webservices/rest", 200L)
                ),
                null, null, null
        );
        SemanticScholarEnrichmentAdapter blankAdapter = new SemanticScholarEnrichmentAdapter(
                RestClient.create(), blankKeyProps, rateLimiter,
                io.github.resilience4j.circuitbreaker.CircuitBreaker.ofDefaults("s2BlankTest"),
                io.github.resilience4j.bulkhead.Bulkhead.ofDefaults("s2BlankTest")
        );

        NormalizedPaperDraft input = draft("Skipped Paper", Map.of(ExternalIdType.DOI, "10.1000/s2.skip"), 15, 2, null);
        List<NormalizedPaperDraft> out = blankAdapter.enrichBatch(List.of(input));

        assertThat(out).containsExactly(input);
        WIREMOCK.verify(0, postRequestedFor(urlPathEqualTo("/graph/v1/paper/batch")));
    }

    private NormalizedPaperDraft draft(
            String title, Map<ExternalIdType, String> ids, int citations, int influential, String oaPdfUrl
    ) {
        PaperIntegrityMetadata meta = new PaperIntegrityMetadata(
                DomainProfile.CS_AI, "Computer Science", "AI", List.of(),
                DocumentType.CONFERENCE_MAIN, ReviewStatus.VERIFIED_HIGH, null, null, BigDecimal.ONE, 80,
                TrustSignals.empty()
        );
        return new NormalizedPaperDraft(
                title, "Abstract", LocalDate.of(2024, 2, 1), 2024, null,
                "NeurIPS", VenueTier.TOP_CONF, List.of("cs.LG"), false, null, false, oaPdfUrl, null,
                citations, influential, BigDecimal.ONE, ids, List.of(), meta
        );
    }
}
