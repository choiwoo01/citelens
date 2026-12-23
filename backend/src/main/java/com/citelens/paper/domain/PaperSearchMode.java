/*
 * @citelens-id: CL-PPR-DOM-020
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: DomainEnum
 * @citelens-role: 논문 검색 실행 모드(LEXICAL, HYBRID_RRF, LEXICAL_FALLBACK) 열거형
 * @citelens-reqs: FR-101, NFR-05
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-020.md
 * @citelens-depends-on: none
 */
package com.citelens.paper.domain;

public enum PaperSearchMode {
    LEXICAL,
    HYBRID_RRF,
    LEXICAL_FALLBACK
}
