/*
 * @citelens-id: CL-ING-PIN-003
 * @citelens-feature: ingestion
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: 사용자 주도 실시간 DOI/arXiv/OpenAlex 논문 Import 유스케이스 인바운드 포트
 * @citelens-reqs: FR-103, NFR-09
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-PIN-003.md
 * @citelens-depends-on: CL-ING-DOM-006
 */
package com.citelens.ingestion.application.port.in;

import com.citelens.ingestion.domain.ImportedPaperSummary;

public interface ImportPaperByIdentifierUseCase {
    record Command(String identifier, boolean generateEmbedding) {}

    ImportedPaperSummary execute(Command command);
}
