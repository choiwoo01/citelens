/*
 * @citelens-id: CL-FLT-DOM-008
 * @citelens-feature: filterassist
 * @citelens-layer: domain
 * @citelens-pattern: DomainPolicy
 * @citelens-role: 과소 결과(2건 미만) 방지 3단계 조건 자동 완화 상태 머신(철회 제외 불변)
 * @citelens-reqs: FR-203, NFR-04
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-DOM-008.md
 * @citelens-depends-on: CL-FLT-DOM-003, CL-FLT-DOM-004, CL-FLT-DOM-005, CL-PPR-DOM-004
 */
package com.citelens.filterassist.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class AutoRelaxationEngine {
    public static final int MIN_TARGET_COUNT = 2;

    public FilterAssistPreview.PresetPreview evaluateWithRelaxation(
            FilterPresetAst initialAst,
            Function<FilterPresetAst, FilterAssistPreview.DryRunMetrics> evaluator
    ) {
        FilterPresetAst current = initialAst;
        FilterAssistPreview.DryRunMetrics metrics = evaluator.apply(current);
        if (metrics.estimatedCount() >= MIN_TARGET_COUNT) {
            return buildPreview(initialAst, current, metrics, false, List.of());
        }

        List<RelaxationEvent> history = new ArrayList<>();
        boolean broadened = false;

        if (Boolean.TRUE.equals(current.hasCode())) {
            current = current.withHasCode(null);
            history.add(new RelaxationEvent(
                    1, "hasCode", "true", "null", "결과 부족으로 코드 공개 필수 조건을 완화했습니다."
            ));
            metrics = evaluator.apply(current);
        }

        if (metrics.estimatedCount() < MIN_TARGET_COUNT && needsTierOrCitationRelax(current)) {
            String before = "minCitations=" + current.minCitations() + ",venueTiers=" + current.venueTiers();
            current = current.withCitationsAndTiers(0, FilterPresetAst.DEFAULT_PEER_REVIEWED_TIERS);
            String after = "minCitations=0,venueTiers=" + current.venueTiers();
            history.add(new RelaxationEvent(
                    2, "minCitations,venueTiers", before, after,
                    "결과 부족으로 최소 인용 수와 학회 등급 범위를 완화했습니다(철회 논문 제외 유지)."
            ));
            metrics = evaluator.apply(current);
        }

        if (metrics.estimatedCount() < MIN_TARGET_COUNT) {
            broadened = true;
            String beforeScope = "year=" + current.yearFrom() + ".." + current.yearTo()
                    + ",categories=" + current.categories();
            current = current.withBroadenedScope();
            history.add(new RelaxationEvent(
                    3, "yearRange,categories", beforeScope, "year=null..null,categories=[]",
                    "최소 추천 결과를 확보하기 위해 연도 및 카테고리 범위를 넓혔습니다."
            ));
            metrics = evaluator.apply(current);

            if (metrics.estimatedCount() < MIN_TARGET_COUNT && !current.keywords().isEmpty()) {
                String beforeKw = current.keywords().toString();
                current = current.withKeywords(List.of());
                history.add(new RelaxationEvent(
                        3, "keywords", beforeKw, "[]",
                        "도메인 내 최소 추천 결과 확보를 위해 키워드 조건을 넓혔습니다."
                ));
                metrics = evaluator.apply(current);
            }
        }

        return buildPreview(initialAst, current, metrics, broadened, history);
    }

    private boolean needsTierOrCitationRelax(FilterPresetAst ast) {
        return ast.minCitations() > 0 || ast.venueTiers().size() < FilterPresetAst.DEFAULT_PEER_REVIEWED_TIERS.size();
    }

    private FilterAssistPreview.PresetPreview buildPreview(
            FilterPresetAst initialAst,
            FilterPresetAst finalAst,
            FilterAssistPreview.DryRunMetrics metrics,
            boolean broadened,
            List<RelaxationEvent> history
    ) {
        return new FilterAssistPreview.PresetPreview(
                initialAst.presetType(),
                initialAst.rationale(),
                finalAst,
                metrics.estimatedCount(),
                metrics.excludedPreprintCount(),
                metrics.excludedRetractedCount(),
                metrics.countMode(),
                metrics.cacheHit(),
                broadened,
                metrics.yearlyDistribution(),
                metrics.samplePapers(),
                history
        );
    }
}
