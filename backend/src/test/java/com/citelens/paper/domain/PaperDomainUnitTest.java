package com.citelens.paper.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PaperDomainUnitTest {

    @Test
    void doiNormalizesAndDemotesArxivDoi() {
        Doi arxivDoi = new Doi("https://doi.org/10.48550/arXiv.2305.18290v2");
        assertThat(arxivDoi.isArxivDoi()).isTrue();
        assertThat(arxivDoi.extractArxivId()).contains("2305.18290v2");

        Doi published = new Doi("HTTP://DX.DOI.ORG/10.1145/1234567");
        assertThat(published.isArxivDoi()).isFalse();
        assertThat(published.value()).isEqualTo("10.1145/1234567");
    }

    @Test
    void arxivIdStripsPrefixAndSplitsVersion() {
        ArxivId id = ArxivId.parse("arXiv:2005.11401v3");
        assertThat(id.baseId()).isEqualTo("2005.11401");
        assertThat(id.version()).isEqualTo(3);

        ArxivId noVer = ArxivId.parse("https://arxiv.org/abs/1706.03762");
        assertThat(noVer.baseId()).isEqualTo("1706.03762");
        assertThat(noVer.version()).isNull();
    }

    @Test
    void venueClassifierMapsAliasesAndFallbacks() {
        VenueClassifier classifier = new VenueClassifier(
                Map.of(
                        "neurips", VenueTier.TOP_CONF,
                        "nips", VenueTier.TOP_CONF,
                        "tpami", VenueTier.TOP_JOURNAL
                ),
                List.of("arxiv", "corr")
        );
        assertThat(classifier.classify("NIPS")).isEqualTo(VenueTier.TOP_CONF);
        assertThat(classifier.classify("IEEE TPAMI")).isEqualTo(VenueTier.TOP_JOURNAL);
        assertThat(classifier.classify("arXiv preprint")).isEqualTo(VenueTier.PREPRINT_ONLY);
        assertThat(classifier.classify("Workshop on Tiny ML")).isEqualTo(VenueTier.OTHER_VENUE);
        assertThat(classifier.classify(null)).isEqualTo(VenueTier.PREPRINT_ONLY);
    }

    @Test
    void citationAccelerationAppliesLaplaceSmoothing() {
        CitationAccelerationCalculator calc = new CitationAccelerationCalculator();
        BigDecimal result = calc.calculate(23, 12, 11);
        assertThat(result).isEqualByComparingTo("1.000");

        BigDecimal newborn = calc.calculate(5, 2, 0);
        assertThat(newborn).isEqualByComparingTo("2.917");
    }

    @Test
    void keysetCursorRoundTripsAndRejectsMalformedToken() {
        KeysetCursor cursor = new KeysetCursor("12.345", 99L);
        String encoded = cursor.encode();
        assertThat(KeysetCursor.decode(encoded)).isEqualTo(cursor);
        assertThatThrownBy(() -> KeysetCursor.decode("not-a-valid-cursor"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void filterCriteriaValidatesBounds() {
        assertThatThrownBy(() -> new PaperFilterCriteria(
                null, List.of(), List.of(), 2025, 2020, null, null, PaperSortBy.CITATION_COUNT, null, 20
        )).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PaperFilterCriteria(
                null, List.of(), List.of(), null, null, null, null, PaperSortBy.CITATION_COUNT, null, 51
        )).isInstanceOf(IllegalArgumentException.class);
    }
}
