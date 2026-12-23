package com.citelens.paper.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.citelens.shared.domain.PaperId;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class HybridSearchDomainUnitTest {

    @Test
    void embeddingVectorNormalizesAndSerializesSafely() {
        float[] raw = new float[EmbeddingVector.EXPECTED_DIMENSIONS];
        raw[0] = 3.0f;
        raw[1] = 4.0f;
        EmbeddingVector vec = new EmbeddingVector(raw);

        assertThat(vec.dimensions()).isEqualTo(768);
        assertThat(vec.values()[0]).isCloseTo(0.6f, org.assertj.core.data.Offset.offset(1e-6f));
        assertThat(vec.values()[1]).isCloseTo(0.8f, org.assertj.core.data.Offset.offset(1e-6f));
        assertThat(vec.toPgVectorLiteral()).startsWith("[0.600000,0.800000,0.000000,").endsWith("]");

        // Defensive clone check
        float[] copy = vec.values();
        copy[0] = 99.0f;
        assertThat(vec.values()[0]).isCloseTo(0.6f, org.assertj.core.data.Offset.offset(1e-6f));
    }

    @Test
    void embeddingVectorRejectsWrongDimensionNanAndZeroNorm() {
        assertThatThrownBy(() -> new EmbeddingVector(new float[128]))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new EmbeddingVector(new float[768]))
                .isInstanceOf(IllegalArgumentException.class);
        float[] withNan = new float[768];
        withNan[0] = Float.NaN;
        assertThatThrownBy(() -> new EmbeddingVector(withNan))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rrfPromotesDualHitAndBreaksTiesDeterministically() {
        PaperSummaryView p1 = summary(1L, 50);
        PaperSummaryView p2 = summary(2L, 120);
        PaperSummaryView p3 = summary(3L, 200);
        PaperSummaryView p4 = summary(4L, 100);

        ReciprocalRankFusion rrf = new ReciprocalRankFusion();
        List<PaperSummaryView> fused = rrf.fuse(
                List.of(p1, p2, p4),
                List.of(p3, p2, p1),
                4
        );

        // p1: 1/61 + 1/63, p2: 1/62 + 1/62 -> p1 > p2 > p3 (1/61) > p4 (1/63)
        assertThat(fused).extracting(v -> v.paperId().value()).containsExactly(1L, 2L, 3L, 4L);

        // Tie break by citationCount DESC when both appear only once at rank 1
        List<PaperSummaryView> tied = rrf.fuse(List.of(summary(10L, 50)), List.of(summary(20L, 300)), 2);
        assertThat(tied).extracting(v -> v.paperId().value()).containsExactly(20L, 10L);
        assertThat(rrf.fuse(List.of(), List.of(), 5)).isEmpty();
    }

    private PaperSummaryView summary(long id, int citations) {
        return new PaperSummaryView(
                new PaperId(id), "Paper " + id, LocalDate.of(2024, 1, 1), 2024, "NeurIPS",
                VenueTier.TOP_CONF, DomainProfile.CS_AI, DocumentType.CONFERENCE_MAIN,
                ReviewStatus.VERIFIED_HIGH, BigDecimal.ONE, 90, List.of(), null, List.of("cs.CL"),
                false, null, true, citations, citations / 5, BigDecimal.ONE
        );
    }
}
