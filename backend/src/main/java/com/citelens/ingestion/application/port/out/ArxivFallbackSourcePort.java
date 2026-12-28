/*
 * @citelens-id: CL-ING-POU-009
 * @citelens-feature: ingestion
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: OpenAlex 미색인 arXiv 논문 폴백 조회 반부패(ACL) 포트
 * @citelens-reqs: FR-103
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-POU-009.md
 * @citelens-depends-on: CL-PPR-DOM-011
 */
package com.citelens.ingestion.application.port.out;

import com.citelens.paper.domain.NormalizedPaperDraft;
import java.util.Optional;

public interface ArxivFallbackSourcePort {
    Optional<NormalizedPaperDraft> fetchDraftByArxivId(String rawArxivId);
}
