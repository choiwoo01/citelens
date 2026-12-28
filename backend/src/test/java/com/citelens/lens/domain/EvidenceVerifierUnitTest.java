package com.citelens.lens.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.citelens.lens.application.service.RunFullTextLensHandler;
import com.citelens.lens.domain.FullTextCandidate;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.shared.domain.PaperId;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.Method;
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

    @Test
    void attachesSameSectionNeighborsAndEnforcesNfr07BoundsAndSafeUrls() {
        IndexedDocument doc = IndexedDocument.of(
                new PaperId(3L),
                "Evidence Jump Paper",
                "FULL_TEXT_VERIFIED",
                List.of(
                        new IndexedDocument.Sentence("sec1_s01", "Intro", "Intro sentence should stay out."),
                        new IndexedDocument.Sentence("sec2_s01", "Method", "Previous context sentence in method section."),
                        new IndexedDocument.Sentence("sec2_s02", "Method", "Our sparse router cuts FLOPs by half."),
                        new IndexedDocument.Sentence("sec2_s03", "Method", "Following context sentence explains caching."),
                        new IndexedDocument.Sentence("sec3_s01", "Results", "Different section must not leak.")
                )
        );
        PaperLens.AxisContent raw = new PaperLens.AxisContent(
                "VERIFIED", "희소 라우터", "상세", null, null, null, null, null, null,
                List.of(new PaperLens.Evidence("Method", "sec2_s02", "Our sparse router cuts FLOPs by half.", 1.0))
        );
        var verified = verifier.verifyAxis(LensAxisType.FRAMING, raw, doc, "https://arxiv.org/pdf/2401.00001.pdf");
        PaperLens.Evidence ev = verified.content().evidence().get(0);
        assertThat(ev.contextBefore()).isEqualTo("Previous context sentence in method section.");
        assertThat(ev.contextAfter()).isEqualTo("Following context sentence explains caching.");
        assertThat(ev.oaSourceUrl()).isEqualTo("https://arxiv.org/pdf/2401.00001.pdf");

        var introResult = verifier.verifyAxis(
                LensAxisType.FRAMING,
                new PaperLens.AxisContent("VERIFIED", "h", "d", null, null, null, null, null, null,
                        List.of(new PaperLens.Evidence("Intro", "sec1_s01", "Intro sentence should stay out.", 1.0))),
                doc,
                "javascript:alert(1)"
        );
        PaperLens.Evidence introEv = introResult.content().evidence().get(0);
        assertThat(introEv.contextBefore()).isNull();
        assertThat(introEv.contextAfter()).isNull();
        assertThat(introEv.oaSourceUrl()).isNull();

        PaperLens.Evidence capped = new PaperLens.Evidence(
                "Method", "sec2_s01", "q".repeat(900), 1.0, "b".repeat(500), "a".repeat(500), "https://example.org/p.pdf"
        );
        assertThat(capped.verbatimQuote().length()).isLessThanOrEqualTo(600);
        assertThat(capped.contextBefore().length()).isLessThanOrEqualTo(300);
        assertThat(capped.contextAfter().length()).isLessThanOrEqualTo(300);
        assertThat(capped.verbatimQuote().length() + capped.contextBefore().length() + capped.contextAfter().length())
                .isLessThanOrEqualTo(1_200);
    }

    @Test
    void deserializesLegacyFourFieldEvidenceJsonWithNullOptionalFields() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        String legacyJson = """
                {
                  "sectionTitle": "Abstract",
                  "sentenceId": "sec0_s01",
                  "verbatimQuote": "Legacy quote preserved across schema upgrade.",
                  "matchScore": 0.97
                }
                """;
        PaperLens.Evidence parsed = mapper.readValue(legacyJson, PaperLens.Evidence.class);
        assertThat(parsed.sectionTitle()).isEqualTo("Abstract");
        assertThat(parsed.sentenceId()).isEqualTo("sec0_s01");
        assertThat(parsed.verbatimQuote()).isEqualTo("Legacy quote preserved across schema upgrade.");
        assertThat(parsed.matchScore()).isEqualTo(0.97);
        assertThat(parsed.contextBefore()).isNull();
        assertThat(parsed.contextAfter()).isNull();
        assertThat(parsed.oaSourceUrl()).isNull();
    }

    @Test
    void blocksCrossSectionSameTitleNeighborsRejectsUnsafeUrlsAndValidatesOaSourceUrl() throws Exception {
        IndexedDocument doc = IndexedDocument.of(
                new PaperId(9L),
                "Same Title Sections",
                "FULL_TEXT_VERIFIED",
                List.of(
                        new IndexedDocument.Sentence("sec1_s01", "Body", "Section one text."),
                        new IndexedDocument.Sentence("sec2_s01", "Body", "Section two text.")
                )
        );
        IndexedDocument.SentenceNeighbors sec2 = doc.findNeighbors("sec2_s01");
        assertThat(sec2.before()).isNull();
        assertThat(sec2.after()).isNull();

        PaperLens.Evidence upper = new PaperLens.Evidence("M", "sec2_s01", "q", 1.0, null, null, "HTTPS://arxiv.org/pdf/2401.1.pdf");
        assertThat(upper.oaSourceUrl()).isEqualTo("HTTPS://arxiv.org/pdf/2401.1.pdf");
        for (String bad : List.of("https://", "https://user:pass@evil.com/a", "https://evil.com\nheader", "https://a b")) {
            PaperLens.Evidence rejected = new PaperLens.Evidence("M", "sec2_s01", "q", 1.0, null, null, bad);
            assertThat(rejected.oaSourceUrl()).as("Expected null for %s", bad).isNull();
        }
        String highSurrogateEdge = "z".repeat(599) + "\uD83D\uDE00" + "w";
        PaperLens.Evidence surrogateSafe = new PaperLens.Evidence("M", "sec2_s01", highSurrogateEdge, 1.0);
        assertThat(Character.isHighSurrogate(surrogateSafe.verbatimQuote().charAt(surrogateSafe.verbatimQuote().length() - 1))).isFalse();

        RunFullTextLensHandler handler = new RunFullTextLensHandler(null, null, null, List.of(), null, verifier);
        Method resolve = RunFullTextLensHandler.class.getDeclaredMethod("resolveOaSourceUrl", FullTextCandidate.class);
        resolve.setAccessible(true);
        FullTextCandidate spacedPdf = new FullTextCandidate(new PaperId(1L), "T", "A", ReviewStatus.VERIFIED_HIGH, DomainProfile.CS_AI, true, "  https://arxiv.org/pdf/2401.2.pdf  ", "cc-by", null);
        assertThat(resolve.invoke(handler, spacedPdf)).isEqualTo("https://arxiv.org/pdf/2401.2.pdf");
        FullTextCandidate badPmcid = new FullTextCandidate(new PaperId(1L), "T", "A", ReviewStatus.VERIFIED_HIGH, DomainProfile.BIOMED_HEALTH, true, null, "cc-by", "PMC123/../../evil");
        assertThat(resolve.invoke(handler, badPmcid)).isNull();
        FullTextCandidate goodPmcid = new FullTextCandidate(new PaperId(1L), "T", "A", ReviewStatus.VERIFIED_HIGH, DomainProfile.BIOMED_HEALTH, true, null, "cc-by", "PMC123456");
        assertThat(resolve.invoke(handler, goodPmcid)).isEqualTo("https://pmc.ncbi.nlm.nih.gov/articles/PMC123456/");
    }
}
