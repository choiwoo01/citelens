/*
 * @citelens-id: CL-TRE-DOM-002
 * @citelens-feature: dependencytree
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: DB 재귀 CTE 1차 추출 후보 인용 간선 불변 record
 * @citelens-reqs: FR-301
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-DOM-002.md
 * @citelens-depends-on: none
 */
package com.citelens.dependencytree.domain;

public record CandidateEdge(
        long citingPaperId,
        long citedPaperId,
        int depth,
        boolean isInfluential,
        String intentType,
        double baseEdgeScore
) {}
