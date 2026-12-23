/*
 * @citelens-id: CL-PPR-DOM-007
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: ValueEnum
 * @citelens-role: 논문 검색 정렬 기준 열거형
 * @citelens-reqs: FR-101
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-007.md
 * @citelens-depends-on: none
 */
package com.citelens.paper.domain;

public enum PaperSortBy {
    CITATION_COUNT,
    INFLUENTIAL_CITATIONS,
    CITATION_ACCELERATION,
    PUBLISHED_DATE,
    FWCI
}
