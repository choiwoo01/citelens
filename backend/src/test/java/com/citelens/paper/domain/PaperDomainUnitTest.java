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
    void venueClassifierMapsAliasesCoreRankAndWorkshop() {
        VenueClassifier classifier = new VenueClassifier(
                Map.of("neurips", VenueTier.TOP_CONF, "nips", VenueTier.TOP_CONF, "tpami", VenueTier.TOP_JOURNAL),
                List.of("arxiv", "corr"),
                Map.of("neurips", "A*", "tpami", "A*"),
                List.of("workshop", "findings")
        );
        assertThat(classifier.classify("NIPS")).isEqualTo(VenueTier.TOP_CONF);
        assertThat(classifier.coreRank("NeurIPS")).isEqualTo("A*");
        assertThat(classifier.isWorkshop("NeurIPS Workshop on Safe AI")).isTrue();
        assertThat(classifier.coreRank("NeurIPS Workshop on Safe AI")).isNull();
        assertThat(classifier.classify("IEEE TPAMI")).isEqualTo(VenueTier.TOP_JOURNAL);
        assertThat(classifier.classify("arXiv preprint")).isEqualTo(VenueTier.PREPRINT_ONLY);
        assertThat(classifier.classify(null)).isEqualTo(VenueTier.PREPRINT_ONLY);
    }

    @Test
    void peerReviewClassifierHandlesMultiSignalPromotionEocAndNoise() {
        PeerReviewStatusClassifier clf = new PeerReviewStatusClassifier();

        // 1. paratext/erratum/editorial excluded as noise
        var noise = clf.classify(VenueTier.OTHER_VENUE,
                new TrustSignals(true, true, true, true, true, null, false, "journal", "paratext", false, null));
        assertThat(noise.reviewStatus()).isEqualTo(ReviewStatus.EXCLUDED_NOISE);
        assertThat(noise.documentType()).isEqualTo(DocumentType.EXCLUDED_NOISE);

        // 2. Retraction Watch Expression of Concern overrides binary OpenAlex is_retracted=true
        var eoc = clf.classify(VenueTier.TOP_JOURNAL,
                new TrustSignals(true, true, false, true, true, "A*", false, "journal", "article", true, "Expression of concern"));
        assertThat(eoc.reviewStatus()).isEqualTo(ReviewStatus.CONCERN_FLAGGED);

        // 3. Confirmed Retraction stays RETRACTED
        var retracted = clf.classify(VenueTier.TOP_CONF,
                new TrustSignals(true, true, true, false, true, "A*", false, "conference", "article", false, "Retraction"));
        assertThat(retracted.reviewStatus()).isEqualTo(ReviewStatus.RETRACTED);

        // 4. Correction remains verified/peer-reviewed
        var correction = clf.classify(VenueTier.TOP_JOURNAL,
                new TrustSignals(true, true, false, true, true, "A*", false, "journal", "article", false, "Correction"));
        assertThat(correction.reviewStatus()).isEqualTo(ReviewStatus.VERIFIED_HIGH);

        // 5. Accepted location promotes preprint venue to VERIFIED_HIGH when TOP_CONF/DOAJ/DBLP/CWTS Core
        var promoted = clf.classify(VenueTier.TOP_CONF,
                new TrustSignals(false, true, false, false, false, "A*", false, "repository", "article", false, null));
        assertThat(promoted.reviewStatus()).isEqualTo(ReviewStatus.VERIFIED_HIGH);
        assertThat(promoted.documentType()).isEqualTo(DocumentType.CONFERENCE_MAIN);

        // 6. Workshop separated from main conference track
        var workshop = clf.classify(VenueTier.OTHER_VENUE,
                new TrustSignals(true, true, true, false, false, null, true, "conference", "article", false, null));
        assertThat(workshop.documentType()).isEqualTo(DocumentType.WORKSHOP);

        // 7. Plain repository submittedVersion stays PREPRINT
        var preprint = clf.classify(VenueTier.PREPRINT_ONLY,
                new TrustSignals(false, false, false, false, false, null, false, "repository", "preprint", false, null));
        assertThat(preprint.reviewStatus()).isEqualTo(ReviewStatus.PREPRINT);
        assertThat(preprint.documentType()).isEqualTo(DocumentType.PREPRINT);
    }

    @Test
    void domainProfileMapsOpenAlexTaxonomy() {
        assertThat(DomainProfile.fromOpenAlexDomainField("Physical Sciences", "Computer Science"))
                .isEqualTo(DomainProfile.CS_AI);
        assertThat(DomainProfile.fromOpenAlexDomainField("Health Sciences", "Medicine"))
                .isEqualTo(DomainProfile.BIOMED_HEALTH);
        assertThat(DomainProfile.fromOpenAlexDomainField("Social Sciences", "Economics"))
                .isEqualTo(DomainProfile.GENERAL);
    }

    @Test
    void citationAccelerationAppliesLaplaceSmoothing() {
        CitationAccelerationCalculator calc = new CitationAccelerationCalculator();
        assertThat(calc.calculate(23, 12, 11)).isEqualByComparingTo("1.000");
        assertThat(calc.calculate(5, 2, 0)).isEqualByComparingTo("2.917");
    }

    @Test
    void keysetCursorRoundTripsAndRejectsMalformedToken() {
        KeysetCursor cursor = new KeysetCursor("12.345", 99L);
        assertThat(KeysetCursor.decode(cursor.encode())).isEqualTo(cursor);
        assertThatThrownBy(() -> KeysetCursor.decode("not-a-valid-cursor"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void filterCriteriaValidatesBoundsIncludingFwci() {
        assertThatThrownBy(() -> new PaperFilterCriteria(
                null, List.of(), List.of(), 2025, 2020, null, null, PaperSortBy.CITATION_COUNT, null, 20
        )).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PaperFilterCriteria(
                null, List.of(), List.of(), null, null, null, null,
                DomainProfile.CS_AI, true, true, List.of(), new BigDecimal("-0.5"), List.of(),
                PaperSortBy.FWCI, null, 20
        )).isInstanceOf(IllegalArgumentException.class);
    }
}
