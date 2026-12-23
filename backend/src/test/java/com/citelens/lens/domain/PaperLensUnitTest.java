package com.citelens.lens.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.citelens.paper.domain.ReviewStatus;
import com.citelens.shared.domain.PaperId;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PaperLensUnitTest {

    @Test
    void promptVersionValidatesNonBlankFormat() {
        PromptVersion pv = new PromptVersion("lens-v1.0");
        assertThat(pv.value()).isEqualTo("lens-v1.0");
        assertThatThrownBy(() -> new PromptVersion("  ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PromptVersion(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void paperLensEnforcesSourceModeSchemaAndImmutableCollections() {
        var axis = new PaperLens.AxisContent(
                "VERIFIED", "headline", "detail", null, null, null, null, null, null,
                List.of(new PaperLens.Evidence("Abstract", "sec0_s01", "We propose...", 0.99))
        );
        PaperLens lens = new PaperLens(
                new PaperId(1L),
                "ABSTRACT_ONLY",
                1,
                new PromptVersion("lens-v1.0"),
                "gemini-helium",
                Map.of(LensAxisType.FRAMING, axis),
                List.of("LIMITATIONS"),
                100,
                50,
                Instant.parse("2026-12-23T00:00:00Z")
        );
        assertThat(lens.axes()).containsKey(LensAxisType.FRAMING);
        assertThat(lens.omittedAxes()).containsExactly("LIMITATIONS");
        VerificationStatus verified = new VerificationStatus.Verified(0.95);
        VerificationStatus omitted = new VerificationStatus.OmittedUnverified("below threshold");
        assertThat(verified).isInstanceOf(VerificationStatus.Verified.class);
        assertThat(omitted).isInstanceOf(VerificationStatus.OmittedUnverified.class);
        assertThatThrownBy(() -> new VerificationStatus.Verified(1.5))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new PaperLens(
                new PaperId(1L), "INVALID_MODE", 1, new PromptVersion("lens-v1.0"),
                "gemini-helium", Map.of(), List.of(), 0, 0, Instant.now()
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new PaperLens(
                new PaperId(1L), "ABSTRACT_ONLY", 0, new PromptVersion("lens-v1.0"),
                "gemini-helium", Map.of(), List.of(), 0, 0, Instant.now()
        )).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void paperAbstractSnapshotCarriesReviewStatusAndValidatesInputs() {
        PaperAbstractSnapshot snap = new PaperAbstractSnapshot(
                new PaperId(7L), "Title", "Abstract text", ReviewStatus.VERIFIED_HIGH
        );
        assertThat(snap.reviewStatus().isAllowedForLensExtraction()).isTrue();

        PaperAbstractSnapshot defaulted = new PaperAbstractSnapshot(
                new PaperId(8L), "Title", "Abstract text", null
        );
        assertThat(defaulted.reviewStatus()).isEqualTo(ReviewStatus.PREPRINT);
        assertThat(defaulted.reviewStatus().isAllowedForLensExtraction()).isFalse();

        assertThatThrownBy(() -> new PaperAbstractSnapshot(
                new PaperId(9L), "", "Abstract", ReviewStatus.VERIFIED_HIGH
        )).isInstanceOf(IllegalArgumentException.class);
    }
}
