/*
 * @citelens-id: CL-FLT-POU-001
 * @citelens-feature: filterassist
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: 외부 LLM(Gemini) 3종 필터 프리셋 AST 생성 포트
 * @citelens-reqs: FR-201, NFR-03
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-POU-001.md
 * @citelens-depends-on: CL-FLT-DOM-003, CL-PPR-DOM-012
 */
package com.citelens.filterassist.application.port.out;

import com.citelens.filterassist.domain.FilterPresetAst;
import com.citelens.paper.domain.DomainProfile;
import java.util.List;

public interface FilterPresetLlmPort {
    List<FilterPresetAst> generatePresets(String question, DomainProfile domainProfile, boolean peerReviewedOnly);
}
