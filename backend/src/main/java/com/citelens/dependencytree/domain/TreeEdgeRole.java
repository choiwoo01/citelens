/*
 * @citelens-id: CL-TRE-DOM-001
 * @citelens-feature: dependencytree
 * @citelens-layer: domain
 * @citelens-pattern: ValueEnum
 * @citelens-role: 의존성 트리 간선 역할(PRIMARY 트리 골격, CROSS_LINK 보조 교차) 열거형
 * @citelens-reqs: FR-301, FR-302
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-DOM-001.md
 * @citelens-depends-on: none
 */
package com.citelens.dependencytree.domain;

public enum TreeEdgeRole {
    PRIMARY,
    CROSS_LINK
}
