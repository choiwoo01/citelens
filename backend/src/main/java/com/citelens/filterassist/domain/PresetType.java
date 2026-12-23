/*
 * @citelens-id: CL-FLT-DOM-001
 * @citelens-feature: filterassist
 * @citelens-layer: domain
 * @citelens-pattern: ValueEnum
 * @citelens-role: 자연어 필터 추천 3종 프리셋 유형 열거형
 * @citelens-reqs: FR-201
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-DOM-001.md
 * @citelens-depends-on: none
 */
package com.citelens.filterassist.domain;

public enum PresetType {
    FOUNDATIONAL_LINEAGE,
    RECENT_MOMENTUM,
    PRACTICAL_IMPLEMENTATION
}
