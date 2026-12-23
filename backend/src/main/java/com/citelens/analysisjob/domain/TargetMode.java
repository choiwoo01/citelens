/*
 * @citelens-id: CL-JOB-DOM-002
 * @citelens-feature: analysisjob
 * @citelens-layer: domain
 * @citelens-pattern: ValueEnum
 * @citelens-role: 저자 관점 분석 대상 모드(FULL_TEXT, ABSTRACT_FALLBACK) 열거형
 * @citelens-reqs: FR-502
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-DOM-002.md
 * @citelens-depends-on: none
 */
package com.citelens.analysisjob.domain;

public enum TargetMode {
    FULL_TEXT,
    ABSTRACT_FALLBACK
}
