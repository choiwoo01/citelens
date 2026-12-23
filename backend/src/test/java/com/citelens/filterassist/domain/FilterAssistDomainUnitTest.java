package com.citelens.filterassist.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.PaperSortBy;
import com.citelens.paper.domain.VenueTier;
import java.util.List;
import org.junit.jupiter.api.Test;

class FilterAssistDomainUnitTest {

    @Test
    void sanitizesFilterPresetAstWithWhitelistsAndCaps() {
        FilterPresetAst ast = new FilterPresetAst(
                PresetType.FOUNDATIONAL_LINEAGE,
                "   ",
                List.of("RAG'; DROP TABLE papers;--", "RAG", "two!", "three", "four", "five"),
                List.of("cs.IR", "evil.CAT", "cs.IR", "cs.CL", "cs.LG", "cs.AI", "cs.DB"),
                2025,
                2019,
                List.of(),
                false,
                -5,
                null
        );

        assertThat(ast.rationale()).isNotBlank();
        assertThat(ast.keywords()).containsExactly("rag drop table papers", "rag", "two", "three");
        assertThat(ast.categories()).containsExactly("cs.IR", "cs.CL", "cs.LG", "cs.AI");
        assertThat(ast.yearFrom()).isEqualTo(2019);
        assertThat(ast.yearTo()).isEqualTo(2025);
        assertThat(ast.venueTiers()).containsExactly(VenueTier.TOP_CONF, VenueTier.TOP_JOURNAL, VenueTier.OTHER_VENUE);
        assertThat(ast.hasCode()).isNull();
        assertThat(ast.minCitations()).isZero();
        assertThat(ast.sortBy()).isEqualTo(PaperSortBy.CITATION_ACCELERATION);
    }

    @Test
    void producesOrderInvariantNormalizedFilterHashes() {
        FilterPresetAst a = new FilterPresetAst(
                PresetType.FOUNDATIONAL_LINEAGE, "r1",
                List.of("transformer", "retrieval"), List.of("cs.CL", "cs.IR"),
                2020, 2025, List.of(VenueTier.TOP_JOURNAL, VenueTier.TOP_CONF),
                Boolean.TRUE, 10, PaperSortBy.CITATION_COUNT
        );
        FilterPresetAst b = new FilterPresetAst(
                PresetType.RECENT_MOMENTUM, "different rationale",
                List.of("retrieval", "transformer"), List.of("cs.IR", "cs.CL"),
                2020, 2025, List.of(VenueTier.TOP_CONF, VenueTier.TOP_JOURNAL),
                Boolean.TRUE, 10, PaperSortBy.CITATION_COUNT
        );

        assertThat(NormalizedFilterHash.hashDryRun(a, DomainProfile.CS_AI, true))
                .isEqualTo(NormalizedFilterHash.hashDryRun(b, DomainProfile.CS_AI, true));
        assertThat(NormalizedFilterHash.hashDryRun(a, DomainProfile.CS_AI, true))
                .isNotEqualTo(NormalizedFilterHash.hashDryRun(a, DomainProfile.CS_AI, false));
        assertThat(NormalizedFilterHash.hashQuestion("  RAG   검색 ", DomainProfile.CS_AI, true, "filter-assist-v1.0"))
                .isEqualTo(NormalizedFilterHash.hashQuestion("rag 검색", DomainProfile.CS_AI, true, "filter-assist-v1.0"));
    }

    @Test
    void generatesThreeDistinctFallbackPresetsForKoreanAndEnglishQueries() {
        RuleBasedPresetFallback fallback = new RuleBasedPresetFallback();
        List<FilterPresetAst> presets = fallback.generate("RAG 검색 정확도와 transformer 최적화");

        assertThat(presets).hasSize(3);
        assertThat(presets.stream().map(FilterPresetAst::presetType).distinct()).hasSize(3);
        assertThat(presets.get(0).keywords()).contains("retrieval", "quantization", "transformer");
        assertThat(presets.get(0).categories()).allMatch(FilterPresetAst.ALLOWED_CATEGORIES::contains);
        assertThat(presets.get(2).hasCode()).isTrue();
    }

    @Test
    void relaxesProgressivelyAcrossThreeStepsWithoutRelaxingRetractionPolicy() {
        AutoRelaxationEngine engine = new AutoRelaxationEngine();
        FilterPresetAst initial = new FilterPresetAst(
                PresetType.PRACTICAL_IMPLEMENTATION, "strict preset",
                List.of("nonexistent"), List.of("cs.IR"),
                2024, 2025, List.of(VenueTier.TOP_CONF),
                Boolean.TRUE, 500, PaperSortBy.INFLUENTIAL_CITATIONS
        );

        FilterAssistPreview.PresetPreview relaxed = engine.evaluateWithRelaxation(initial, ast -> {
            int count = ast.keywords().isEmpty() ? 5 : 0;
            return new FilterAssistPreview.DryRunMetrics(count, 2, 1, CountMode.EXACT, false, List.of(), List.of());
        });

        assertThat(relaxed.estimatedCount()).isEqualTo(5);
        assertThat(relaxed.fallbackBroadened()).isTrue();
        assertThat(relaxed.relaxationHistory()).extracting(RelaxationEvent::step)
                .containsExactly(1, 2, 3, 3);
        assertThat(relaxed.criteria().hasCode()).isNull();
        assertThat(relaxed.criteria().minCitations()).isZero();
        assertThat(relaxed.criteria().venueTiers())
                .containsExactly(VenueTier.TOP_CONF, VenueTier.TOP_JOURNAL, VenueTier.OTHER_VENUE);
        assertThat(relaxed.criteria().keywords()).isEmpty();
    }
}
