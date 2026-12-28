/*
 * @citelens-id: CL-ING-PIN-002
 * @citelens-feature: ingestion
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: 단일 논문 대상 Semantic Scholar 인용 문맥·입장 보강 유스케이스 포트
 * @citelens-reqs: FR-303, NFR-07
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-PIN-002.md
 * @citelens-depends-on: CL-SHR-DOM-001
 */
package com.citelens.ingestion.application.port.in;

import com.citelens.shared.domain.PaperId;

public interface EnrichCitationContextsUseCase {
    EnrichResult enrich(PaperId paperId);

    record EnrichResult(long paperId, int fetchedCount, int edgesUpdated, boolean partialFailure) {}
}
