/*
 * @citelens-id: CL-ING-POU-003
 * @citelens-feature: ingestion
 * @citelens-layer: port-out
 * @citelens-pattern: StrategyPort
 * @citelens-role: Hub-and-Spoke 분야별·신뢰성 보강(Enrichment) 어댑터 전략 포트
 * @citelens-reqs: FR-102, FR-501
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-POU-003.md
 * @citelens-depends-on: CL-PPR-DOM-011, CL-PPR-DOM-012
 */
package com.citelens.ingestion.application.port.out;

import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.NormalizedPaperDraft;
import java.util.List;

public interface PaperEnrichmentPort {
    String adapterName();

    boolean supports(DomainProfile profile);

    List<NormalizedPaperDraft> enrichBatch(List<NormalizedPaperDraft> drafts);
}
