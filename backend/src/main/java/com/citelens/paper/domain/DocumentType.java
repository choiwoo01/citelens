/*
 * @citelens-id: CL-PPR-DOM-013
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: ValueEnum
 * @citelens-role: 학술 문서 유형(연구 논문, 메인 학회, 서베이, 워크숍, 프리프린트, 노이즈) 열거형
 * @citelens-reqs: FR-101, FR-102
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-013.md
 * @citelens-depends-on: none
 */
package com.citelens.paper.domain;

public enum DocumentType {
    RESEARCH_ARTICLE,
    CONFERENCE_MAIN,
    SURVEY_REVIEW,
    WORKSHOP,
    PREPRINT,
    EXCLUDED_NOISE
}
