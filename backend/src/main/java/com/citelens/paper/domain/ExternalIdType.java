/*
 * @citelens-id: CL-PPR-DOM-003
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: ValueEnum
 * @citelens-role: 외부 학술 식별자 유형(DOI, ARXIV, OPENALEX, S2, DBLP, PMID, PMCID) 열거형
 * @citelens-reqs: FR-102
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-003.md
 * @citelens-depends-on: none
 */
package com.citelens.paper.domain;

public enum ExternalIdType {
    DOI,
    ARXIV,
    OPENALEX,
    S2,
    DBLP,
    PMID,
    PMCID
}
