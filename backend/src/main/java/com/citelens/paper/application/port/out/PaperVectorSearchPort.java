/*
 * @citelens-id: CL-PPR-POU-003
 * @citelens-feature: paper
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: pgvector 코사인 유사도 Top-K 조회 및 임베딩 저장 아웃바운드 포트
 * @citelens-reqs: FR-101, NFR-01
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-POU-003.md
 * @citelens-depends-on: CL-PPR-DOM-009, CL-PPR-DOM-010, CL-PPR-DOM-019, CL-SHR-DOM-001
 */
package com.citelens.paper.application.port.out;

import com.citelens.paper.domain.EmbeddingVector;
import com.citelens.paper.domain.PaperFilterCriteria;
import com.citelens.paper.domain.PaperSummaryView;
import com.citelens.shared.domain.PaperId;
import java.util.List;
import java.util.Optional;

public interface PaperVectorSearchPort {
    List<PaperSummaryView> searchByVector(PaperFilterCriteria criteria, EmbeddingVector queryVector, int topK);

    void saveEmbedding(PaperId paperId, EmbeddingVector vector, String modelName);

    List<PaperEmbeddingTarget> findPapersMissingEmbedding(int limit);

    Optional<PaperEmbeddingTarget> findPaperMissingEmbedding(PaperId paperId);

    int countMissingEmbeddings();

    record PaperEmbeddingTarget(PaperId paperId, String title, String abstractText) {}
}
