/*
 * @citelens-id: CL-ING-APP-002
 * @citelens-feature: ingestion
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: 외부 S2 문맥 조회(트랜잭션 분리)·입장 분류·citation_edges 갱신 오케스트레이션 핸들러
 * @citelens-reqs: FR-303, NFR-05, NFR-07
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-APP-002.md
 * @citelens-depends-on: CL-ING-DOM-004, CL-ING-PIN-002, CL-ING-POU-006, CL-ING-POU-007, CL-SHR-DOM-001
 */
package com.citelens.ingestion.application.service;

import com.citelens.ingestion.application.port.in.EnrichCitationContextsUseCase;
import com.citelens.ingestion.application.port.out.CitationContextSourcePort;
import com.citelens.ingestion.application.port.out.CitationEdgeContextUpdatePort;
import com.citelens.ingestion.domain.CitationStanceClassifier;
import com.citelens.shared.domain.PaperId;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class EnrichCitationContextsHandler implements EnrichCitationContextsUseCase {
    private final CitationEdgeContextUpdatePort edgeUpdatePort;
    private final CitationContextSourcePort sourcePort;
    private final CitationStanceClassifier classifier;
    private final Clock clock;

    public EnrichCitationContextsHandler(
            CitationEdgeContextUpdatePort edgeUpdatePort,
            CitationContextSourcePort sourcePort,
            CitationStanceClassifier classifier,
            Clock clock
    ) {
        this.edgeUpdatePort = edgeUpdatePort;
        this.sourcePort = sourcePort;
        this.classifier = classifier;
        this.clock = clock;
    }

    @Override
    public EnrichResult enrich(PaperId paperId) {
        Optional<CitationEdgeContextUpdatePort.PaperLookupRef> refOpt = edgeUpdatePort.findLookupRef(paperId);
        if (refOpt.isEmpty()) {
            return new EnrichResult(paperId.value(), 0, 0, false);
        }
        String lookupId = refOpt.get().resolveS2LookupId();
        // Intentionally outside @Transactional so DB connections are never held during external S2 HTTP calls.
        CitationContextSourcePort.FetchOutcome outcome =
                sourcePort.fetchContextsForPaper(lookupId, true, true);
        if (outcome.contexts().isEmpty()) {
            return new EnrichResult(paperId.value(), 0, 0, outcome.partialFailure());
        }
        List<CitationEdgeContextUpdatePort.EdgeContextUpdate> updates = outcome.contexts().stream()
                .map(ctx -> {
                    var classified = classifier.classify(ctx.intents(), ctx.contexts());
                    return new CitationEdgeContextUpdatePort.EdgeContextUpdate(
                            ctx.peerS2Id(), ctx.peerDoi(), ctx.peerArxivId(),
                            ctx.citingIsTarget(), ctx.isInfluential(),
                            classified.intentType(), classified.stance(), classified.boundedContexts()
                    );
                })
                .toList();
        int updated = edgeUpdatePort.updateEdgeContexts(paperId, updates, clock.instant());
        return new EnrichResult(paperId.value(), outcome.contexts().size(), updated, outcome.partialFailure());
    }
}
