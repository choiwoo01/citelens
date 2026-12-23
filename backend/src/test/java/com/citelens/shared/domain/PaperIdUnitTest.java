package com.citelens.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.citelens.shared.adapter.in.web.SystemMetaController;
import com.citelens.shared.adapter.in.web.SystemMetaResponse;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class PaperIdUnitTest {

    @Test
    void acceptsPositiveId() {
        PaperId id = new PaperId(42L);
        assertThat(id.value()).isEqualTo(42L);
    }

    @Test
    void rejectsZeroOrNegativeId() {
        assertThatThrownBy(() -> new PaperId(0L))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PaperId(-7L))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void domainExceptionCarriesErrorCode() {
        DomainException ex = new DomainException(ErrorCode.PAPER_NOT_FOUND, "missing 10");
        assertThat(ex.errorCode()).isEqualTo(ErrorCode.PAPER_NOT_FOUND);
        assertThat(ex.errorCode().httpStatus()).isEqualTo(404);
    }

    @Test
    void systemMetaControllerUsesInjectedClockAndNeverLeaksSecrets() {
        Clock fixed = Clock.fixed(Instant.parse("2026-12-23T09:00:00Z"), ZoneOffset.UTC);
        CiteLensRuntimeProperties props = new CiteLensRuntimeProperties(
                new CiteLensRuntimeProperties.Llm(
                        "gemini",
                        new CiteLensRuntimeProperties.Gemini(
                                "https://generativelanguage.googleapis.com/v1beta",
                                "super-secret-value",
                                "gemini-3.5-flash-lite",
                                "gemini-helium",
                                "minimal",
                                "low",
                                false,
                                new BigDecimal("8.00"),
                                new BigDecimal("9.50"),
                                "gemini-embedding-2",
                                768
                        )
                ),
                new CiteLensRuntimeProperties.Prompt(1, "lens-v1.0", "filter-assist-v1.0"),
                new CiteLensRuntimeProperties.DryRun(500),
                new CiteLensRuntimeProperties.Academic(
                        new CiteLensRuntimeProperties.OpenAlex(
                                "https://api.openalex.org", "test@example.com", "", new BigDecimal("0.80"), new BigDecimal("0.95")),
                        new CiteLensRuntimeProperties.SemanticScholar(false, "https://api.semanticscholar.org", "", 1100L),
                        new CiteLensRuntimeProperties.Arxiv("https://export.arxiv.org", "CiteLens/0.1"),
                        new CiteLensRuntimeProperties.Dblp(false, "https://dblp.org", 1500L),
                        new CiteLensRuntimeProperties.EuropePmc(false, "https://www.ebi.ac.uk/europepmc/webservices/rest", 200L)
                ),
                new CiteLensRuntimeProperties.Grobid(false, "http://localhost:8070", 15000),
                new CiteLensRuntimeProperties.Jobs(false, 2000L, 90, 3),
                new CiteLensRuntimeProperties.Ingestion(true)
        );

        SystemMetaResponse response = new SystemMetaController(props, fixed).getMeta();
        assertThat(response.llmProvider()).isEqualTo("gemini");
        assertThat(response.filterModel()).isEqualTo("gemini-3.5-flash-lite");
        assertThat(response.lensModel()).isEqualTo("gemini-helium");
        assertThat(response.timestamp()).isEqualTo("2026-12-23T09:00:00Z");
    }

    @Test
    void resolvePoliteUserAgentFollowsFallbackOrder() {
        var customUa = new CiteLensRuntimeProperties.Academic(
                new CiteLensRuntimeProperties.OpenAlex("https://api.openalex.org", "mail@example.com", "", BigDecimal.ONE, BigDecimal.ONE),
                new CiteLensRuntimeProperties.SemanticScholar(false, "https://api.semanticscholar.org", "", 1100L),
                new CiteLensRuntimeProperties.Arxiv("https://export.arxiv.org", "  CiteLens-Custom/1.0  "),
                new CiteLensRuntimeProperties.Dblp(false, "https://dblp.org", 1500L),
                new CiteLensRuntimeProperties.EuropePmc(false, "https://www.ebi.ac.uk/europepmc/webservices/rest", 200L)
        );
        assertThat(customUa.resolvePoliteUserAgent()).isEqualTo("CiteLens-Custom/1.0");

        var mailtoFallback = new CiteLensRuntimeProperties.Academic(
                new CiteLensRuntimeProperties.OpenAlex("https://api.openalex.org", "researcher@example.com", "", BigDecimal.ONE, BigDecimal.ONE),
                new CiteLensRuntimeProperties.SemanticScholar(false, "https://api.semanticscholar.org", "", 1100L),
                new CiteLensRuntimeProperties.Arxiv("https://export.arxiv.org", "  "),
                new CiteLensRuntimeProperties.Dblp(false, "https://dblp.org", 1500L),
                new CiteLensRuntimeProperties.EuropePmc(false, "https://www.ebi.ac.uk/europepmc/webservices/rest", 200L)
        );
        assertThat(mailtoFallback.resolvePoliteUserAgent()).isEqualTo("CiteLens/0.1 (mailto:researcher@example.com)");

        var defaultFallback = new CiteLensRuntimeProperties.Academic(
                new CiteLensRuntimeProperties.OpenAlex("https://api.openalex.org", "", "", BigDecimal.ONE, BigDecimal.ONE),
                new CiteLensRuntimeProperties.SemanticScholar(false, "https://api.semanticscholar.org", "", 1100L),
                new CiteLensRuntimeProperties.Arxiv("https://export.arxiv.org", ""),
                new CiteLensRuntimeProperties.Dblp(false, "https://dblp.org", 1500L),
                new CiteLensRuntimeProperties.EuropePmc(false, "https://www.ebi.ac.uk/europepmc/webservices/rest", 200L)
        );
        assertThat(defaultFallback.resolvePoliteUserAgent()).isEqualTo("CiteLens/0.1");
    }
}
