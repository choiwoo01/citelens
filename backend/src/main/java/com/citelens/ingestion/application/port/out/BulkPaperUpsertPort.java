/*
 * @citelens-id: CL-ING-POU-002
 * @citelens-feature: ingestion
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: JDBC Batch 멱등 Upsert 영속화 포트
 * @citelens-reqs: FR-102, NFR-03
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-POU-002.md
 * @citelens-depends-on: CL-PPR-DOM-011
 */
package com.citelens.ingestion.application.port.out;

import com.citelens.paper.domain.NormalizedPaperDraft;
import java.util.List;

public interface BulkPaperUpsertPort {
    UpsertResult upsertBatch(List<NormalizedPaperDraft> drafts);

    record UpsertResult(int papersUpserted, int edgesUpserted, int insertedCount) {
        public UpsertResult(int papersUpserted, int edgesUpserted) {
            this(papersUpserted, edgesUpserted, 0);
        }
    }
}
