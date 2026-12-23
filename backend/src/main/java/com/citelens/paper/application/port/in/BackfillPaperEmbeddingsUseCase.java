/*
 * @citelens-id: CL-PPR-PIN-002
 * @citelens-feature: paper
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: 미생성 논문 pgvector 임베딩 배치 백필 유스케이스 인바운드 포트
 * @citelens-reqs: FR-101, NFR-01, NFR-03
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-PIN-002.md
 * @citelens-depends-on: none
 */
package com.citelens.paper.application.port.in;

public interface BackfillPaperEmbeddingsUseCase {
    Result execute(int limit);

    record Result(
            int scanned,
            int embedded,
            int failed,
            int remainingWithoutEmbedding,
            String modelName,
            long elapsedMillis
    ) {}
}
