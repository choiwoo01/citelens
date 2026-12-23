/*
 * @citelens-id: CL-FLT-AIN-001
 * @citelens-feature: filterassist
 * @citelens-layer: adapter-in
 * @citelens-pattern: ResponseDtoRecord
 * @citelens-role: FilterAssistPreviewResponse OpenAPI 1:1 매핑 응답 DTO 및 명시적 Mapper
 * @citelens-reqs: FR-201, FR-202, FR-203
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-AIN-001.md
 * @citelens-depends-on: CL-FLT-DOM-003, CL-FLT-DOM-004, CL-FLT-DOM-005, CL-PPR-DOM-010
 */
package com.citelens.filterassist.adapter.in.web;

import com.citelens.filterassist.domain.FilterAssistPreview;
import com.citelens.filterassist.domain.FilterPresetAst;
import com.citelens.filterassist.domain.RelaxationEvent;
import com.citelens.paper.domain.PaperSummaryView;
import java.math.BigDecimal;
import java.util.List;

public record FilterAssistResponseDto(
        boolean degradedMode,
        String promptVersion,
        List<PresetPreviewDto> presets
) {
    public static FilterAssistResponseDto from(FilterAssistPreview preview) {
        return new FilterAssistResponseDto(
                preview.degradedMode(),
                preview.promptVersion(),
                preview.presets().stream().map(PresetPreviewDto::from).toList()
        );
    }

    public record PresetPreviewDto(
            String presetType,
            String rationale,
            CriteriaDto criteria,
            int estimatedCount,
            int excludedPreprintCount,
            int excludedRetractedCount,
            String countMode,
            boolean cacheHit,
            boolean fallbackBroadened,
            List<YearlyCountDto> yearlyDistribution,
            List<PaperSummaryDto> samplePapers,
            List<RelaxationEventDto> relaxationHistory
    ) {
        static PresetPreviewDto from(FilterAssistPreview.PresetPreview p) {
            return new PresetPreviewDto(
                    p.presetType().name(), p.rationale(), CriteriaDto.from(p.criteria()),
                    p.estimatedCount(), p.excludedPreprintCount(), p.excludedRetractedCount(),
                    p.countMode().name(), p.cacheHit(), p.fallbackBroadened(),
                    p.yearlyDistribution().stream().map(y -> new YearlyCountDto(y.year(), y.count())).toList(),
                    p.samplePapers().stream().map(PaperSummaryDto::from).toList(),
                    p.relaxationHistory().stream().map(RelaxationEventDto::from).toList()
            );
        }
    }

    public record CriteriaDto(
            String presetType,
            List<String> keywords,
            List<String> categories,
            Integer yearFrom,
            Integer yearTo,
            List<String> venueTiers,
            Boolean hasCode,
            int minCitations,
            String sortBy
    ) {
        static CriteriaDto from(FilterPresetAst ast) {
            return new CriteriaDto(
                    ast.presetType().name(), ast.keywords(), ast.categories(),
                    ast.yearFrom(), ast.yearTo(),
                    ast.venueTiers().stream().map(Enum::name).toList(),
                    ast.hasCode(), ast.minCitations(), ast.sortBy().name()
            );
        }
    }

    public record YearlyCountDto(int year, int count) {}

    public record RelaxationEventDto(int step, String field, String before, String after, String reason) {
        static RelaxationEventDto from(RelaxationEvent e) {
            return new RelaxationEventDto(e.step(), e.field(), e.before(), e.after(), e.reason());
        }
    }

    public record PaperSummaryDto(
            long paperId,
            String title,
            int publishedYear,
            String venueRaw,
            String venueTier,
            String domainProfile,
            String documentType,
            String reviewStatus,
            BigDecimal fwci,
            Integer citedByPercentile,
            List<String> topics,
            String retractionReason,
            List<String> categories,
            boolean hasCode,
            String primaryRepoUrl,
            boolean isOpenAccess,
            int citationCount,
            int influentialCitations,
            BigDecimal citationAcceleration
    ) {
        static PaperSummaryDto from(PaperSummaryView v) {
            return new PaperSummaryDto(
                    v.paperId().value(), v.title(), v.publishedYear(), v.venueRaw(),
                    v.venueTier().name(), v.domainProfile().name(), v.documentType().name(),
                    v.reviewStatus().name(), v.fwci(), v.citedByPercentile(), v.topics(),
                    v.retractionReason(), v.categories(), v.hasCode(), v.primaryRepoUrl(),
                    v.isOpenAccess(), v.citationCount(), v.influentialCitations(), v.citationAcceleration()
            );
        }
    }
}
