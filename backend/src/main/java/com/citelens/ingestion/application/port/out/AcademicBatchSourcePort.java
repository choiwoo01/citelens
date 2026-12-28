/*
 * @citelens-id: CL-ING-POU-001
 * @citelens-feature: ingestion
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: 외부 학술 API 배치 조회 반부패 계층(ACL) 포트
 * @citelens-reqs: FR-102, FR-501
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-POU-001.md
 * @citelens-depends-on: CL-PPR-DOM-011
 */
package com.citelens.ingestion.application.port.out;

import com.citelens.paper.domain.NormalizedPaperDraft;
import java.util.List;
import java.util.Optional;

public interface AcademicBatchSourcePort {
    List<NormalizedPaperDraft> fetchByArxivIds(List<String> arxivIds);

    List<NormalizedPaperDraft> fetchByOpenAlexIds(List<String> openAlexIds);

    List<NormalizedPaperDraft> fetchByDois(List<String> dois);

    default Optional<NormalizedPaperDraft> fetchSingleByDoiIncludingNoise(String doi) {
        return fetchByDois(List.of(doi)).stream().findFirst();
    }

    default Optional<NormalizedPaperDraft> fetchSingleByArxivIncludingNoise(String arxivId) {
        return fetchByArxivIds(List.of(arxivId)).stream().findFirst();
    }

    default Optional<NormalizedPaperDraft> fetchSingleByOpenAlexIncludingNoise(String openAlexId) {
        return fetchByOpenAlexIds(List.of(openAlexId)).stream().findFirst();
    }
}
