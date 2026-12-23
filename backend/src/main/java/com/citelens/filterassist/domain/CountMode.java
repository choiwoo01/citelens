/*
 * @citelens-id: CL-FLT-DOM-002
 * @citelens-feature: filterassist
 * @citelens-layer: domain
 * @citelens-pattern: ValueEnum
 * @citelens-role: Dry-Run 예상 건수 산정 모드(EXACT, CAPPED, APPROXIMATE) 열거형
 * @citelens-reqs: FR-202
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-DOM-002.md
 * @citelens-depends-on: none
 */
package com.citelens.filterassist.domain;

public enum CountMode {
    EXACT,
    CAPPED,
    APPROXIMATE
}
