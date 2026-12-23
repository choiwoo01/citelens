/*
 * @citelens-id: CL-TRE-DOM-006
 * @citelens-feature: dependencytree
 * @citelens-layer: domain
 * @citelens-pattern: ValueEnum
 * @citelens-role: 의존성 트리 탐색 방향(BACKWARD 선행 근거, FORWARD 후속 인용) 열거형
 * @citelens-reqs: FR-301, FR-302
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-DOM-006.md
 * @citelens-depends-on: none
 */
package com.citelens.dependencytree.domain;

public enum TreeDirection {
    BACKWARD,
    FORWARD
}
