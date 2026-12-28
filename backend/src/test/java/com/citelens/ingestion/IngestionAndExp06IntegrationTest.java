package com.citelens.ingestion;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.absent;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.citelens.ingestion.adapter.out.external.DoajCatalogAdapter;
import com.citelens.ingestion.adapter.out.external.OpenAlexBatchAdapter;
import com.citelens.ingestion.adapter.out.external.OpenAlexWorkMapper;
import com.citelens.ingestion.adapter.out.external.RetractionWatchCatalogAdapter;
import com.citelens.ingestion.adapter.out.external.SsrfSafeHttpClient;
import com.citelens.ingestion.application.port.out.BulkPaperUpsertPort;
import com.citelens.ingestion.application.port.out.ExternalBudgetGuardPort;
import com.citelens.ingestion.application.port.out.ExternalRateLimiterPort;
import com.citelens.ingestion.domain.DailyBudgetTracker;
import com.citelens.paper.domain.*;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.sql.Date;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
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
    private final OpenAlexWorkMapper openAlexWorkMapper;
    private final ExternalRateLimiterPort rateLimiter;
    private final RetractionWatchCatalogAdapter retractionWatchAdapter;
    private final DoajCatalogAdapter doajCatalogAdapter;
    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;

    @Autowired
    IngestionAndExp06IntegrationTest(
            BulkPaperUpsertPort upsertPort,
            OpenAlexBatchAdapter openAlexAdapter,
            OpenAlexWorkMapper openAlexWorkMapper,
            ExternalRateLimiterPort rateLimiter,
            RetractionWatchCatalogAdapter retractionWatchAdapter,
            DoajCatalogAdapter doajCatalogAdapter,
            JdbcTemplate jdbcTemplate,
            StringRedisTemplate redisTemplate
    ) {
        this.upsertPort = upsertPort;
        this.openAlexAdapter = openAlexAdapter;
        this.openAlexWorkMapper = openAlexWorkMapper;
        this.rateLimiter = rateLimiter;
        this.retractionWatchAdapter = retractionWatchAdapter;
        this.doajCatalogAdapter = doajCatalogAdapter;
        this.jdbcTemplate = jdbcTemplate;
        this.redisTemplate = redisTemplate;
    }

    @BeforeEach
    void cleanTables() {
        WIREMOCK.resetAll();
        Set<String> budgetKeys = redisTemplate.keys("citelens:budget:openalex:*");
        if (budgetKeys != null && !budgetKeys.isEmpty()) {
            redisTemplate.delete(budgetKeys);
        }
        jdbcTemplate.execute("TRUNCATE TABLE outbox_events, analysis_jobs, paper_lenses, citation_edges, paper_external_ids, papers RESTART IDENTITY CASCADE");
    }

    @Test
    void mergesPreprintAndPromotesToVerifiedHighCanonicalPaper() {
        NormalizedPaperDraft preprint = new NormalizedPaperDraft(
                "Direct Preference Optimization", "Preprint abstract", LocalDate.of(2023, 5, 29), 2023, 1,
                "arXiv", VenueTier.PREPRINT_ONLY, List.of("cs.LG"), false, null, true, null, "cc-by-4.0",
                10, 0, BigDecimal.valueOf(1.5), Map.of(ExternalIdType.ARXIV, "2305.18290"), List.of(),
                PaperIntegrityMetadata.defaultPreprint()
        );
        PaperIntegrityMetadata verifiedMeta = new PaperIntegrityMetadata(
                DomainProfile.CS_AI, "Computer Science", "Artificial Intelligence",
                List.of("Reinforcement Learning"), DocumentType.CONFERENCE_MAIN, ReviewStatus.VERIFIED_HIGH,
                null, null, BigDecimal.valueOf(8.25), 99,
                new TrustSignals(true, true, true, false, true, "A*", false, "conference", "article", false, null)
        );
        NormalizedPaperDraft published = new NormalizedPaperDraft(
                "Direct Preference Optimization", "Updated abstract", LocalDate.of(2023, 12, 10), 2023, 2,
                "NeurIPS", VenueTier.TOP_CONF, List.of("cs.LG"), true, "https://github.com/eric-mitchell/direct-preference-optimization",
                true, null, "cc-by-4.0", 500, 120, BigDecimal.valueOf(12.3),
                Map.of(ExternalIdType.ARXIV, "2305.18290", ExternalIdType.DOI, "10.5555/dpo.2023", ExternalIdType.OPENALEX, "W9001"),
                List.of(), verifiedMeta
        );

        upsertPort.upsertBatch(List.of(preprint));
        upsertPort.upsertBatch(List.of(published));

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM papers", Integer.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT venue_tier FROM papers LIMIT 1", String.class)).isEqualTo("TOP_CONF");
        assertThat(jdbcTemplate.queryForObject("SELECT review_status FROM papers LIMIT 1", String.class)).isEqualTo("VERIFIED_HIGH");
        assertThat(jdbcTemplate.queryForObject("SELECT arxiv_version FROM papers LIMIT 1", Integer.class)).isEqualTo(2);
    }

    @Test
    void exp06ApplesToApplesSingleInsertVsMultiRowBatchUpsertAndZeroDuplicates() {
        int n = 1000;
        long singleStart = System.nanoTime();
        Long prevId = null;
        for (int i = 0; i < n; i++) {
            Long id = jdbcTemplate.queryForObject("""
                    INSERT INTO papers (
                        title, abstract_text, published_date, published_year, venue_raw, venue_tier,
                        categories, has_code, is_open_access, citation_count, influential_citation_count,
                        citation_acceleration, domain_profile, document_type, review_status, fwci, trust_signals
                    ) VALUES (?, ?, ?, 2024, 'NeurIPS', 'TOP_CONF', ARRAY['cs.CL'], ?, TRUE, ?, ?, ?, 'CS_AI', 'CONFERENCE_MAIN', 'VERIFIED_HIGH', ?, '{}'::jsonb)
                    RETURNING id
                    """, Long.class,
                    "Single Paper " + i, "Abstract about retrieval " + i, Date.valueOf("2024-01-01"),
                    i % 2 == 0, i, i / 5, BigDecimal.valueOf(i / 10.0), BigDecimal.valueOf(2.0));
            jdbcTemplate.update(
                    "INSERT INTO paper_external_ids (paper_id, id_type, external_id) VALUES (?, 'OPENALEX', ?)",
                    id, "W_SINGLE_" + i);
            if (prevId != null) {
                jdbcTemplate.update(
                        "INSERT INTO citation_edges (citing_paper_id, cited_paper_id, is_influential, intent_type, base_edge_score) VALUES (?, ?, FALSE, 'UNKNOWN', 0.3)",
                        id, prevId);
            }
            prevId = id;
        }
        long singleMs = (System.nanoTime() - singleStart) / 1_000_000L;
        jdbcTemplate.execute("TRUNCATE TABLE citation_edges, paper_external_ids, papers RESTART IDENTITY CASCADE");

        List<NormalizedPaperDraft> batch = new ArrayList<>(n);
        PaperIntegrityMetadata meta = new PaperIntegrityMetadata(
                DomainProfile.CS_AI, "Computer Science", "IR", List.of("RAG"),
                DocumentType.CONFERENCE_MAIN, ReviewStatus.VERIFIED_HIGH, null, null, BigDecimal.valueOf(2.0), 90,
                TrustSignals.empty()
        );
        for (int i = 0; i < n; i++) {
            batch.add(new NormalizedPaperDraft(
                    "Batch Paper " + i, "Abstract about retrieval " + i, LocalDate.of(2024, 1, 1), 2024, null,
                    "NeurIPS", VenueTier.TOP_CONF, List.of("cs.CL"), i % 2 == 0, null, true, null, "cc-by-4.0",
                    i, i / 5, BigDecimal.valueOf(i / 10.0), Map.of(ExternalIdType.OPENALEX, "W_BENCH_" + i),
                    i > 0 ? List.of("W_BENCH_" + (i - 1)) : List.of(), meta
            ));
        }

        long batchStart = System.nanoTime();
        BulkPaperUpsertPort.UpsertResult first = upsertPort.upsertBatch(batch);
        long batchMs = (System.nanoTime() - batchStart) / 1_000_000L;

        // Replay identical batch to prove 0 duplicates
        upsertPort.upsertBatch(batch);

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM papers", Integer.class)).isEqualTo(n);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM citation_edges", Integer.class)).isEqualTo(n - 1);
        assertThat(first.edgesUpserted()).isEqualTo(n - 1);
        assertThat(batchMs).isLessThan(singleMs);
        System.out.printf("[EXP-06] single_insert_1000=%dms (%.1f rows/s) | multi_row_batch_1000=%dms (%.1f rows/s) | speedup=%.2fx | replay_dupes=0%n",
                singleMs, n * 1000.0 / Math.max(singleMs, 1),
                batchMs, n * 1000.0 / Math.max(batchMs, 1),
                (double) singleMs / Math.max(batchMs, 1));
    }

    @Test
    void openAlexScansAllLocationsExcludesParatextAndEnrichesWithLocalCatalogs() {
        WIREMOCK.stubFor(get(urlPathEqualTo("/works"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody("""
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
                              "cited_by_percentile_year": {"min": 99, "max": 100},
                              "primary_topic": {
                                "display_name": "Transformer Models",
                                "subfield": {"display_name": "Artificial Intelligence"},
                                "field": {"display_name": "Computer Science"},
                                "domain": {"display_name": "Physical Sciences"}
                              },
                              "abstract_inverted_index": {"We": [0], "propose": [1], "Transformer.": [2]},
                              "primary_location": {"version": "submittedVersion", "source": {"display_name": "arXiv", "type": "repository"}},
                              "locations": [
                                {"version": "submittedVersion", "source": {"display_name": "arXiv", "type": "repository"}},
                                {"version": "publishedVersion", "is_published": true, "source": {"display_name": "NeurIPS", "type": "conference", "is_core": true}}
                              ],
                              "open_access": {"is_oa": true, "oa_url": "https://arxiv.org/pdf/1706.03762.pdf"},
                              "counts_by_year": [{"year": 2026, "cited_by_count": 12000}, {"year": 2025, "cited_by_count": 10000}],
                              "referenced_works": ["https://openalex.org/W100"]
                            },
                            {
                              "id": "https://openalex.org/W_NOISE",
                              "title": "Cover Image",
                              "type": "paratext",
                              "primary_location": {"source": {"display_name": "Journal X", "type": "journal"}}
                            }
                          ]
                        }
                        """)));

        List<NormalizedPaperDraft> drafts = openAlexAdapter.fetchByArxivIds(List.of("1706.03762"));
        assertThat(drafts).hasSize(1);
        WIREMOCK.verify(1, getRequestedFor(urlPathEqualTo("/works"))
                .withQueryParam("api_key", equalTo("dummy-key"))
                .withQueryParam("mailto", equalTo("test@example.com"))
                .withHeader("User-Agent", equalTo("CiteLens/0.1")));
        NormalizedPaperDraft d = drafts.get(0);
        assertThat(d.venueTier()).isEqualTo(VenueTier.TOP_CONF);
        assertThat(d.integrity().reviewStatus()).isEqualTo(ReviewStatus.VERIFIED_HIGH);
        assertThat(d.integrity().fwci()).isEqualByComparingTo("42.5");
        assertThat(d.integrity().topics()).containsExactly("Transformer Models");

        // Retraction Watch overrides binary is_retracted on EoC + DOAJ verifies journal
        NormalizedPaperDraft eoc = new NormalizedPaperDraft(
                "Disputed Study", "Abstract", LocalDate.of(2024, 6, 20), 2024, null,
                "PLOS ONE", VenueTier.OTHER_VENUE, List.of(), false, null, true, null, "cc-by",
                10, 0, BigDecimal.ZERO, Map.of(ExternalIdType.DOI, "10.9999/concern.paper.002"), List.of(),
                new PaperIntegrityMetadata(DomainProfile.BIOMED_HEALTH, "Medicine", "Clinical", List.of(),
                        DocumentType.RESEARCH_ARTICLE, ReviewStatus.RETRACTED, null, null, null, null,
                        new TrustSignals(true, true, false, false, false, null, false, "journal", "article", true, null))
        );
        List<NormalizedPaperDraft> enriched = doajCatalogAdapter.enrichBatch(retractionWatchAdapter.enrichBatch(List.of(eoc)));
        assertThat(enriched.get(0).integrity().reviewStatus()).isEqualTo(ReviewStatus.CONCERN_FLAGGED);
        assertThat(enriched.get(0).integrity().trustSignals().isInDoaj()).isTrue();
        assertThat(enriched.get(0).integrity().retractionNoticeDoi()).isEqualTo("10.9999/eoc.notice.002");

        WIREMOCK.stubFor(get(urlPathEqualTo("/works")).willReturn(aResponse().withStatus(429)));
        assertThatThrownBy(() -> openAlexAdapter.fetchByOpenAlexIds(List.of("W1706")))
                .isInstanceOf(DomainException.class)
                .extracting(e -> ((DomainException) e).errorCode())
                .isEqualTo(ErrorCode.EXTERNAL_SOURCE_ERROR);
    }

    @Test
    void openAlexOmitsBlankApiKeyAndMailtoQueryParams() {
        WIREMOCK.stubFor(get(urlPathEqualTo("/works"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"results\":[]}")));

        CiteLensRuntimeProperties blankProps = new CiteLensRuntimeProperties(
                null, null, null,
                new CiteLensRuntimeProperties.Academic(
                        new CiteLensRuntimeProperties.OpenAlex(WIREMOCK.baseUrl(), "  ", "", new BigDecimal("0.80"), new BigDecimal("0.95")),
                        new CiteLensRuntimeProperties.SemanticScholar(false, "https://api.semanticscholar.org", "", 1100L),
                        new CiteLensRuntimeProperties.Arxiv("https://export.arxiv.org", "CiteLens/0.1 (mailto:pol@example.com)"),
                        new CiteLensRuntimeProperties.Dblp(false, "https://dblp.org", 1500L),
                        new CiteLensRuntimeProperties.EuropePmc(false, "https://www.ebi.ac.uk/europepmc/webservices/rest", 200L)
                ),
                null, null, null
        );
        DailyBudgetTracker localTracker = new DailyBudgetTracker(
                Clock.systemUTC(), new BigDecimal("0.80"), new BigDecimal("0.95"));
        ExternalBudgetGuardPort localBudgetGuard = new ExternalBudgetGuardPort() {
            @Override
            public boolean consume(String sourceKey, long costMicroUsd) {
                return localTracker.consume(costMicroUsd);
            }

            @Override
            public long currentSpentMicroUsd(String sourceKey) {
                return localTracker.currentSpentMicroUsd();
            }
        };
        OpenAlexBatchAdapter anonymousAdapter = new OpenAlexBatchAdapter(
                new SsrfSafeHttpClient(),
                InetAddress::getAllByName,
                new ObjectMapper(),
                blankProps,
                localBudgetGuard,
                rateLimiter,
                openAlexWorkMapper
        );

        anonymousAdapter.fetchByOpenAlexIds(List.of("W1", "W2"));

        WIREMOCK.verify(1, getRequestedFor(urlPathEqualTo("/works"))
                .withQueryParam("api_key", absent())
                .withQueryParam("mailto", absent())
                .withHeader("User-Agent", equalTo("CiteLens/0.1 (mailto:pol@example.com)")));
    }
}
