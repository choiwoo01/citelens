/*
 * @citelens-id: CL-ING-PIN-001
 * @citelens-feature: ingestion
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: Snowball 시드 코퍼스 역방향 적재 유스케이스 포트
 * @citelens-reqs: FR-102, FR-501
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-PIN-001.md
 * @citelens-depends-on: CL-ING-DOM-001
 */
package com.citelens.ingestion.application.port.in;

import com.citelens.ingestion.domain.IngestionSummary;
import java.util.List;

public interface IngestSeedCorpusUseCase {
    IngestionSummary execute(Command command);

    record Command(List<String> seedArxivIds, int maxHops, int maxRefsPerPaper) {
        public Command {
            seedArxivIds = seedArxivIds == null ? List.of() : List.copyOf(seedArxivIds);
            if (maxHops < 0 || maxHops > 2) {
                throw new IllegalArgumentException("maxHops must be between 0 and 2");
            }
            if (maxRefsPerPaper < 1 || maxRefsPerPaper > 100) {
                throw new IllegalArgumentException("maxRefsPerPaper must be between 1 and 100");
            }
        }
    }
}
