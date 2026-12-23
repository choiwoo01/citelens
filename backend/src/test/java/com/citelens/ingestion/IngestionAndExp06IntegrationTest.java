package com.citelens.ingestion;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.citelens.ingestion.adapter.out.external.OpenAlexBatchAdapter;
import com.citelens.ingestion.application.port.out.BulkPaperUpsertPort;
import com.citelens.paper.domain.ExternalIdType;
import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.paper.domain.VenueTier;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.support.AbstractIntegrationTest;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class IngestionAndExp06IntegrationTest extends AbstractIntegrationTest {

    static final WireMockServer WIREMOCK = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());

    static {
        WIREMOCK.start();
    }

    @DynamicPropertySource
    static void overrideOpenAlex(DynamicPropertyRegistry registry) {
        registry.add("citelens.academic.openalex.base-url", WIREMOCK::baseUrl);
        registry.add("citelens.academic.openalex.mailto", () -> "test@example.com");
        registry.add("citelens.academic.openalex.api-key", () -> "dummy-key");
    }

    @AfterAll
    static void stopWireMock() {
        WIREMOCK.stop();
    }

    private final BulkPaperUpsertPort upsertPort;
    private final OpenAlexBatchAdapter openAlexAdapter;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    IngestionAndExp06IntegrationTest(
            BulkPaperUpsertPort upsertPort,
            OpenAlexBatchAdapter openAlexAdapter,
            JdbcTemplate jdbcTemplate
    ) {
        this.upsertPort = upsertPort;
        this.openAlexAdapter = openAlexAdapter;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void cleanTables() {
        WIREMOCK.resetAll();
        jdbcTemplate.execute("TRUNCATE TABLE outbox_events, analysis_jobs, paper_lenses, citation_edges, paper_external_ids, papers RESTART IDENTITY CASCADE");
    }

    @Test
    void mergesPreprintAndPublishedRecordIntoSingleCanonicalPaper() {
        NormalizedPaperDraft preprint = new NormalizedPaperDraft(
                "Direct Preference Optimization", "Preprint abstract", LocalDate.of(2023, 5, 29), 2023, 1,
                "arXiv", VenueTier.PREPRINT_ONLY, List.of("cs.LG"), false, null, true, null, "cc-by-4.0",
                10, 0, BigDecimal.valueOf(1.5),
                Map.of(ExternalIdType.ARXIV, "2305.18290"), List.of()
        );
        NormalizedPaperDraft published = new NormalizedPaperDraft(
                "Direct Preference Optimization", "Updated abstract", LocalDate.of(2023, 12, 10), 2023, 2,
                "NeurIPS", VenueTier.TOP_CONF, List.of("cs.LG"), true, "https://github.com/eric-mitchell/direct-preference-optimization",
                true, null, "cc-by-4.0", 500, 120, BigDecimal.valueOf(12.3),
                Map.of(ExternalIdType.ARXIV, "2305.18290", ExternalIdType.DOI, "10.5555/dpo.2023", ExternalIdType.OPENALEX, "W9001"),
                List.of()
        );

        upsertPort.upsertBatch(List.of(preprint));
        upsertPort.upsertBatch(List.of(published));

        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM papers", Integer.class);
        assertThat(count).isEqualTo(1);
        String tier = jdbcTemplate.queryForObject("SELECT venue_tier FROM papers LIMIT 1", String.class);
        Integer ver = jdbcTemplate.queryForObject("SELECT arxiv_version FROM papers LIMIT 1", Integer.class);
        assertThat(tier).isEqualTo("TOP_CONF");
        assertThat(ver).isEqualTo(2);
    }

    @Test
    void exp06SingleInsertVsBatchUpsertAndZeroDuplicatesOnReplay() {
        int n = 1000;
        long singleStart = System.nanoTime();
        for (int i = 0; i < n; i++) {
            jdbcTemplate.update(
                    "INSERT INTO papers (title, published_year, venue_tier, citation_count) VALUES (?, 2024, 'OTHER_VENUE', ?)",
                    "Single Row Paper " + i, i
            );
        }
        long singleMs = (System.nanoTime() - singleStart) / 1_000_000L;
        jdbcTemplate.execute("TRUNCATE TABLE paper_external_ids, papers RESTART IDENTITY CASCADE");

        List<NormalizedPaperDraft> batch = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            batch.add(new NormalizedPaperDraft(
                    "Batch Paper " + i, "Abstract about retrieval " + i, LocalDate.of(2024, 1, 1), 2024, null,
                    "NeurIPS", VenueTier.TOP_CONF, List.of("cs.CL"), i % 2 == 0, null, true, null, "cc-by-4.0",
                    i, i / 5, BigDecimal.valueOf(i / 10.0),
                    Map.of(ExternalIdType.OPENALEX, "W_BENCH_" + i),
                    i > 0 ? List.of("W_BENCH_" + (i - 1)) : List.of()
            ));
        }

        long batchStart = System.nanoTime();
        BulkPaperUpsertPort.UpsertResult first = upsertPort.upsertBatch(batch);
        long batchMs = (System.nanoTime() - batchStart) / 1_000_000L;

        // Replay identical batch to prove idempotency (0 duplicate rows)
        upsertPort.upsertBatch(batch);

        Integer totalPapers = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM papers", Integer.class);
        Integer totalEdges = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM citation_edges", Integer.class);
        assertThat(totalPapers).isEqualTo(n);
        assertThat(totalEdges).isEqualTo(n - 1);
        assertThat(first.edgesUpserted()).isEqualTo(n - 1);
        System.out.printf("[EXP-06] single_insert_1000=%dms (%.1f rows/s) | batch_upsert_1000=%dms (%.1f rows/s) | replay_dupes=0%n",
                singleMs, n * 1000.0 / Math.max(singleMs, 1), batchMs, n * 1000.0 / Math.max(batchMs, 1));
    }

    @Test
    void openAlexBatchAdapterMapsAndHandles429() {
        WIREMOCK.stubFor(get(urlPathEqualTo("/works"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody("""
                        {
                          "results": [
                            {
                              "id": "https://openalex.org/W1706",
                              "doi": "https://doi.org/10.48550/arXiv.1706.03762",
                              "title": "Attention Is All You Need",
                              "publication_date": "2017-06-12",
                              "publication_year": 2017,
                              "cited_by_count": 120000,
                              "abstract_inverted_index": {"We": [0], "propose": [1], "Transformer.": [2]},
                              "primary_location": {"license": "cc-by-4.0", "source": {"display_name": "NeurIPS"}},
                              "open_access": {"is_oa": true, "oa_url": "https://arxiv.org/pdf/1706.03762.pdf"},
                              "counts_by_year": [{"year": 2026, "cited_by_count": 12000}, {"year": 2025, "cited_by_count": 10000}],
                              "referenced_works": ["https://openalex.org/W100"]
                            }
                          ]
                        }
                        """)));

        List<NormalizedPaperDraft> drafts = openAlexAdapter.fetchByArxivIds(List.of("1706.03762"));
        assertThat(drafts).hasSize(1);
        NormalizedPaperDraft d = drafts.get(0);
        assertThat(d.externalIds()).containsEntry(ExternalIdType.ARXIV, "1706.03762");
        assertThat(d.externalIds()).doesNotContainKey(ExternalIdType.DOI);
        assertThat(d.venueTier()).isEqualTo(VenueTier.TOP_CONF);
        assertThat(d.abstractText()).isEqualTo("We propose Transformer.");
        assertThat(d.referencedOpenAlexIds()).containsExactly("W100");

        WIREMOCK.stubFor(get(urlPathEqualTo("/works")).willReturn(aResponse().withStatus(429)));
        assertThatThrownBy(() -> openAlexAdapter.fetchByOpenAlexIds(List.of("W1706")))
                .isInstanceOf(DomainException.class)
                .extracting(e -> ((DomainException) e).errorCode())
                .isEqualTo(ErrorCode.EXTERNAL_SOURCE_ERROR);
    }
}
