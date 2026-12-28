/*
 * @citelens-id: CL-ING-POU-007
 * @citelens-feature: ingestion
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: 논문 식별자 조회 및 citation_edges 문맥·입장 배치 갱신 영속 포트
 * @citelens-reqs: FR-303, NFR-07
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-POU-007.md
 * @citelens-depends-on: CL-SHR-DOM-001, CL-TRE-DOM-007
 */
package com.citelens.ingestion.application.port.out;

import com.citelens.dependencytree.domain.CitationStance;
import com.citelens.shared.domain.PaperId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CitationEdgeContextUpdatePort {
    Optional<PaperLookupRef> findLookupRef(PaperId paperId);

    int updateEdgeContexts(PaperId paperId, List<EdgeContextUpdate> updates, Instant enrichedAt);

    record PaperLookupRef(PaperId paperId, String s2Id, String doi, String arxivId) {
        public String resolveS2LookupId() {
            if (s2Id != null && !s2Id.isBlank()) {
                return s2Id.trim();
            }
            if (doi != null && !doi.isBlank()) {
                return "DOI:" + doi.trim();
            }
            if (arxivId != null && !arxivId.isBlank()) {
                return "ARXIV:" + arxivId.trim();
            }
            return null;
        }
    }

    record EdgeContextUpdate(
            String peerS2Id,
            String peerDoi,
            String peerArxivId,
            boolean citingIsTarget,
            boolean isInfluential,
            String intentType,
            CitationStance stance,
            List<String> boundedContexts
    ) {
        public EdgeContextUpdate {
            stance = stance == null ? CitationStance.UNCLASSIFIED : stance;
            boundedContexts = boundedContexts == null ? List.of() : List.copyOf(boundedContexts);
        }
    }
}
