/*
 * @citelens-id: CL-LNS-DOM-001
 * @citelens-feature: lens
 * @citelens-layer: domain
 * @citelens-pattern: ValueEnum
 * @citelens-role: 단일 논문 저자 관점 5축 코드 열거형
 * @citelens-reqs: FR-401
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-DOM-001.md
 * @citelens-depends-on: none
 */
package com.citelens.lens.domain;

public enum LensAxisType {
    FRAMING,
    ASSUMPTIONS,
    POSITIONING,
    TRADEOFFS,
    LIMITATIONS
}
