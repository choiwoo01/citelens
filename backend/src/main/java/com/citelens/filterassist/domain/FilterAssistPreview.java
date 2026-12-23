/*
 * @citelens-id: CL-FLT-DOM-005
 * @citelens-feature: filterassist
 * @citelens-layer: domain
 * @citelens-pattern: DomainAggregate
 * @citelens-role: 필터 추천 3종 프리셋 및 Dry-Run 미리보기 통합 도메인 결과 record
 * @citelens-reqs: FR-201, FR-202, FR-203
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-DOM-005.md
 * @citelens-depends-on: CL-FLT-DOM-001, CL-FLT-DOM-002, CL-FLT-DOM-003, CL-FLT-DOM-004, CL-PPR-DOM-010
 */
package com.citelens.filterassist.domain;

import com.citelens.paper.domain.PaperSummaryView;
import java.util.List;

public record FilterAssistPreview(
        boolean degradedMode,
        String promptVersion,
        List<PresetPreview> presets
) {
    public FilterAssistPreview {
        if (promptVersion == null || promptVersion.isBlank()) {
            throw new IllegalArgumentException("promptVersion must not be blank");
        }
        presets = presets == null ? List.of() : List.copyOf(presets);
    }

    public record YearlyCount(int year, int count) {}

    public record DryRunMetrics(
            int estimatedCount,
            int excludedPreprintCount,
            int excludedRetractedCount,
            CountMode countMode,
            boolean cacheHit,
            List<YearlyCount> yearlyDistribution,
            List<PaperSummaryView> samplePapers
    ) {
        public DryRunMetrics {
            estimatedCount = Math.max(0, estimatedCount);
            excludedPreprintCount = Math.max(0, excludedPreprintCount);
            excludedRetractedCount = Math.max(0, excludedRetractedCount);
            countMode = countMode == null ? CountMode.EXACT : countMode;
            yearlyDistribution = yearlyDistribution == null ? List.of() : List.copyOf(yearlyDistribution);
            samplePapers = samplePapers == null ? List.of() : List.copyOf(samplePapers);
        }

        public DryRunMetrics withCacheHit(boolean hit) {
            return new DryRunMetrics(
                    estimatedCount, excludedPreprintCount, excludedRetractedCount,
                    countMode, hit, yearlyDistribution, samplePapers
            );
        }
    }

    public record PresetPreview(
            PresetType presetType,
            String rationale,
            FilterPresetAst criteria,
            int estimatedCount,
            int excludedPreprintCount,
            int excludedRetractedCount,
            CountMode countMode,
            boolean cacheHit,
            boolean fallbackBroadened,
            List<YearlyCount> yearlyDistribution,
            List<PaperSummaryView> samplePapers,
            List<RelaxationEvent> relaxationHistory
    ) {
        public PresetPreview {
            yearlyDistribution = yearlyDistribution == null ? List.of() : List.copyOf(yearlyDistribution);
            samplePapers = samplePapers == null ? List.of() : List.copyOf(samplePapers);
            relaxationHistory = relaxationHistory == null ? List.of() : List.copyOf(relaxationHistory);
        }
    }
}
