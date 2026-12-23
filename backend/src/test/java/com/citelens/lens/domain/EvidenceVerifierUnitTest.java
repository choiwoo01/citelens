package com.citelens.lens.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.citelens.shared.domain.PaperId;
import java.util.List;
import org.junit.jupiter.api.Test;

class EvidenceVerifierUnitTest {

    private final EvidenceVerifier verifier = new EvidenceVerifier();
    private final OaLicensePolicy licensePolicy = new OaLicensePolicy();

    @Test
    void verifiesLigaturesHyphensAndCitationBracketsAndReplacesWithServerOriginal() {
        String original = "Our fine-tuning method improves transformer accuracy significantly across long contexts [12, 15].";
        IndexedDocument doc = IndexedDocument.of(
                new PaperId(1L),
                "Test Paper",
                "FULL_TEXT_VERIFIED",
                List.of(new IndexedDocument.Sentence("sec2_s01", "Method", original))
        );

        PaperLens.AxisContent raw = new PaperLens.AxisContent(
                "VERIFIED", "효율적 파인튜닝", "상세", null, null, null, null, null, null,
                List.of(new PaperLens.Evidence("LLM Section", "sec2_s01",
                        "Our \uFB01ne-tuning method improves trans-\nformer accuracy significantly across long contexts", 1.0))
        );

        var result = verifier.verifyAxis(LensAxisType.FRAMING, raw, doc);
        assertThat(result.status()).isInstanceOf(VerificationStatus.Verified.class);
        assertThat(result.content().status()).isEqualTo("VERIFIED");
        assertThat(result.content().evidence()).hasSize(1);
        assertThat(result.content().evidence().get(0).verbatimQuote()).isEqualTo(original);
        assertThat(result.content().evidence().get(0).sectionTitle()).isEqualTo("Method");
        assertThat(result.content().evidence().get(0).matchScore()).isGreaterThanOrEqualTo(0.90);
    }

    @Test
    void omitsAxisWhenQuoteIsFabricatedOrSentenceIdMissing() {
        IndexedDocument doc = IndexedDocument.fromAbstract(
                new PaperId(2L), "Paper", "We evaluate retrieval precision on open benchmarks."
        );
        PaperLens.AxisContent hallucinated = new PaperLens.AxisContent(
                "VERIFIED", "환각 주장", "상세", null, null, null, null, null, null,
                List.of(new PaperLens.Evidence("Abstract", "sec0_s01", "Completely invented quantum teleportation result.", 1.0))
        );
        PaperLens.AxisContent badId = new PaperLens.AxisContent(
                "VERIFIED", "잘못된 ID", "상세", null, null, null, null, null, null,
                List.of(new PaperLens.Evidence("Abstract", "sec9_s99", "We evaluate retrieval precision.", 1.0))
        );

        var r1 = verifier.verifyAxis(LensAxisType.LIMITATIONS, hallucinated, doc);
        var r2 = verifier.verifyAxis(LensAxisType.ASSUMPTIONS, badId, doc);

        assertThat(r1.status()).isInstanceOf(VerificationStatus.OmittedUnverified.class);
        assertThat(r1.content().status()).isEqualTo("OMITTED_UNVERIFIED");
        assertThat(r1.content().evidence()).isEmpty();
        assertThat(r2.status()).isInstanceOf(VerificationStatus.OmittedUnverified.class);
    }

    @Test
    void enforcesOpenAccessLicenseWhitelist() {
        assertThat(licensePolicy.isFullTextAllowed(true, "cc-by")).isTrue();
        assertThat(licensePolicy.isFullTextAllowed(true, "cc-by-4.0")).isTrue();
        assertThat(licensePolicy.isFullTextAllowed(true, "pmc-open")).isTrue();
        assertThat(licensePolicy.isFullTextAllowed(true, "arxiv")).isTrue();
        assertThat(licensePolicy.isFullTextAllowed(true, "elsevier-closed")).isFalse();
        assertThat(licensePolicy.isFullTextAllowed(false, "cc-by")).isFalse();
        assertThat(licensePolicy.isFullTextAllowed(true, "")).isFalse();
    }
}
