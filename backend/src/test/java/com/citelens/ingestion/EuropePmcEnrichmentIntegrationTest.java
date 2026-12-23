package com.citelens.ingestion;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.citelens.ingestion.adapter.out.external.EuropePmcEnrichmentAdapter;
import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.ExternalIdType;
import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.paper.domain.PaperIntegrityMetadata;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.TrustSignals;
import com.citelens.paper.domain.VenueTier;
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
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class EuropePmcEnrichmentIntegrationTest extends AbstractIntegrationTest {

    static final WireMockServer WIREMOCK = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());

    static {
        WIREMOCK.start();
    }

    @DynamicPropertySource
    static void overrideEuropePmc(DynamicPropertyRegistry registry) {
        registry.add("citelens.academic.europe-pmc.enabled", () -> "true");
        registry.add("citelens.academic.europe-pmc.base-url", WIREMOCK::baseUrl);
        registry.add("citelens.academic.europe-pmc.min-interval-ms", () -> "50");
    }

    @AfterAll
    static void stopWireMock() {
        WIREMOCK.stop();
    }

    private final EuropePmcEnrichmentAdapter adapter;

    @Autowired
    EuropePmcEnrichmentIntegrationTest(EuropePmcEnrichmentAdapter adapter) {
        this.adapter = adapter;
    }

    @BeforeEach
    void reset() {
        WIREMOCK.resetAll();
    }

    @Test
    void enrichesBiomedDraftWithPmidPmcidMeshAndRetractionSignal() {
        assertThat(adapter.supports(DomainProfile.BIOMED_HEALTH)).isTrue();
        assertThat(adapter.supports(DomainProfile.CS_AI)).isFalse();

        WIREMOCK.stubFor(get(urlPathEqualTo("/search"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"resultList":{"result":[{
                                  "pmid":"39991234",
                                  "pmcid":"PMC11223344",
                                  "isOpenAccess":"Y",
                                  "meshHeadingList":{"meshHeading":[{"descriptorName":"Immunotherapy"},{"descriptorName":"Neoplasms"}]},
                                  "pubTypeList":{"pubType":["Clinical Trial","Journal Article","Retracted Publication"]}
                                }]}}
                                """)));

        TrustSignals baseSignals = new TrustSignals(
                true, true, false, false, false, null, false, "journal", "article", false, null
        );
        PaperIntegrityMetadata meta = new PaperIntegrityMetadata(
                DomainProfile.BIOMED_HEALTH, "Medicine", "Oncology", List.of("Cancer"),
                DocumentType.RESEARCH_ARTICLE, ReviewStatus.PEER_REVIEWED, null, null,
                new BigDecimal("2.50"), 80, baseSignals
        );
        NormalizedPaperDraft draft = new NormalizedPaperDraft(
                "Biomed Trial Study", "Abstract", LocalDate.of(2024, 5, 1), 2024, null,
                "Lancet", VenueTier.TOP_JOURNAL, List.of(), false, null, false, null, null,
                50, 10, BigDecimal.ONE, Map.of(ExternalIdType.DOI, "10.1016/example.2024"), List.of(), meta
        );

        List<NormalizedPaperDraft> enriched = adapter.enrichBatch(List.of(draft));
        NormalizedPaperDraft out = enriched.get(0);

        assertThat(out.externalIds()).containsEntry(ExternalIdType.PMID, "39991234");
        assertThat(out.externalIds()).containsEntry(ExternalIdType.PMCID, "PMC11223344");
        assertThat(out.integrity().topics()).contains("Immunotherapy", "Neoplasms", "Clinical Trial");
        assertThat(out.integrity().reviewStatus()).isEqualTo(ReviewStatus.RETRACTED);
        assertThat(out.isOpenAccess()).isTrue();
        assertThat(out.oaLicense()).isEqualTo("pmc-open");
        WIREMOCK.verify(1, getRequestedFor(urlPathEqualTo("/search"))
                .withHeader("User-Agent", equalTo("CiteLens/0.1")));
    }
}
