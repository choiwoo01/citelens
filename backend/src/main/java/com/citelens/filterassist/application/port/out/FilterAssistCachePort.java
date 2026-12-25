/*
 * @citelens-id: CL-FLT-POU-003
 * @citelens-feature: filterassist
 * @citelens-layer: port-out
 * @citelens-pattern: CachePort
 * @citelens-role: 정규화 질문·Dry-Run 해시 캐시 및 스탬피드 방지 락 포트
 * @citelens-reqs: FR-201, FR-202, NFR-01, NFR-05
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-POU-003.md
 * @citelens-depends-on: CL-FLT-DOM-003, CL-FLT-DOM-005
 */
package com.citelens.filterassist.application.port.out;

import com.citelens.filterassist.domain.FilterAssistPreview;
import com.citelens.filterassist.domain.FilterPresetAst;
import java.util.List;
import java.util.Optional;

public interface FilterAssistCachePort {
    Optional<List<FilterPresetAst>> getQuestionPresets(String questionHash);

    void putQuestionPresets(String questionHash, List<FilterPresetAst> presets);

    Optional<FilterAssistPreview.DryRunMetrics> getDryRun(String dryRunHash);

    void putDryRun(String dryRunHash, FilterAssistPreview.DryRunMetrics metrics);

    Optional<String> tryAcquireDryRunLock(String dryRunHash);

    boolean releaseDryRunLock(String dryRunHash, String ownerToken);
}
