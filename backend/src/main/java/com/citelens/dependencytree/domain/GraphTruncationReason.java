/*
 * @citelens-id: CL-TRE-DOM-009
 * @citelens-feature: dependencytree
 * @citelens-layer: domain
 * @citelens-pattern: ValueEnum
 * @citelens-role: 의존성 트리 CTE·가지치기 종료 및 절삭 사유 열거형
 * @citelens-reqs: FR-301, FR-302, FR-303
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-DOM-009.md
 * @citelens-depends-on: none
 */
package com.citelens.dependencytree.domain;

public enum GraphTruncationReason {
    COMPLETE,
    DEPTH_LIMIT,
    HUB_PRUNED,
    MAX_NODES_CAP,
    CYCLE_REMOVED
}
