/*
 * @citelens-id: CL-ING-POU-006
 * @citelens-feature: ingestion
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: 외부 학술 API(Semantic Scholar) 인용·참조 문맥 조회 반부패 포트(부분 실패 신호 포함)
 * @citelens-reqs: FR-303, NFR-05
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-POU-006.md
 * @citelens-depends-on: none
 */
package com.citelens.ingestion.application.port.out;

import java.util.List;

public interface CitationContextSourcePort {
    FetchOutcome fetchContextsForPaper(
            String s2LookupId,
            boolean includeReferences,
            boolean includeCitations
    );

    record FetchOutcome(List<ExternalEdgeContext> contexts, boolean partialFailure) {
        public FetchOutcome {
            contexts = contexts == null ? List.of() : List.copyOf(contexts);
        }
    }

    record ExternalEdgeContext(
            String peerS2Id,
            String peerDoi,
            String peerArxivId,
            boolean citingIsTarget,
            boolean isInfluential,
            List<String> intents,
            List<String> contexts
    ) {
        public ExternalEdgeContext {
            intents = intents == null ? List.of() : List.copyOf(intents);
            contexts = contexts == null ? List.of() : List.copyOf(contexts);
        }
    }
}
