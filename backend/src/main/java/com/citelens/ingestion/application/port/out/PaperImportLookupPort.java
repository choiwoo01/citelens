/*
 * @citelens-id: CL-ING-POU-008
 * @citelens-feature: ingestion
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: 실시간 Import 멱등 조회 및 결과 요약 영속 포트
 * @citelens-reqs: FR-103
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-POU-008.md
 * @citelens-depends-on: CL-ING-DOM-006, CL-PPR-DOM-003
 */
package com.citelens.ingestion.application.port.out;

import com.citelens.ingestion.domain.ImportedPaperSummary;
import com.citelens.paper.domain.ExternalIdType;
import java.util.Map;
import java.util.Optional;

public interface PaperImportLookupPort {
    Optional<ImportedPaperSummary> findExistingByExternalId(ExternalIdType idType, String externalId);

    Optional<Long> findPaperIdByExternalIds(Map<ExternalIdType, String> externalIds);

    Optional<ImportedPaperSummary> findSummaryByPaperId(long paperId);
}
