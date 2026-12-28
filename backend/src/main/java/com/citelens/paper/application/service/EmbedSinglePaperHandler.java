/*
 * @citelens-id: CL-PPR-APP-004
 * @citelens-feature: paper
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: 트랜잭션 외부에서 단일 논문 pgvector 임베딩을 생성·저장하는 핸들러
 * @citelens-reqs: FR-103, NFR-01, NFR-05
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-APP-004.md
 * @citelens-depends-on: CL-PPR-DOM-019, CL-PPR-PIN-004, CL-PPR-POU-002, CL-PPR-POU-003, CL-SHR-CFG-003, CL-SHR-DOM-001
 */
package com.citelens.paper.application.service;

import com.citelens.paper.application.port.in.EmbedSinglePaperUseCase;
import com.citelens.paper.application.port.out.PaperVectorSearchPort;
import com.citelens.paper.application.port.out.TextEmbeddingPort;
import com.citelens.paper.domain.EmbeddingVector;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.PaperId;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class EmbedSinglePaperHandler implements EmbedSinglePaperUseCase {
    private final PaperVectorSearchPort vectorSearchPort;
    private final TextEmbeddingPort textEmbeddingPort;
    private final CiteLensRuntimeProperties properties;

    public EmbedSinglePaperHandler(
            PaperVectorSearchPort vectorSearchPort,
            TextEmbeddingPort textEmbeddingPort,
            CiteLensRuntimeProperties properties
    ) {
        this.vectorSearchPort = vectorSearchPort;
        this.textEmbeddingPort = textEmbeddingPort;
        this.properties = properties;
    }

    @Override
    public boolean embedIfMissing(PaperId paperId) {
        Optional<PaperVectorSearchPort.PaperEmbeddingTarget> targetOpt =
                vectorSearchPort.findPaperMissingEmbedding(paperId);
        if (targetOpt.isEmpty()) {
            return false;
        }
        // Intentionally outside @Transactional so external Gemini embedding I/O holds no DB connection.
        PaperVectorSearchPort.PaperEmbeddingTarget target = targetOpt.get();
        Optional<EmbeddingVector> vector = textEmbeddingPort.embedDocument(target.title(), target.abstractText());
        if (vector.isEmpty()) {
            return false;
        }
        vectorSearchPort.saveEmbedding(target.paperId(), vector.get(), resolveModelName());
        return true;
    }

    private String resolveModelName() {
        var gemini = properties.llm() != null ? properties.llm().gemini() : null;
        if (gemini == null || gemini.embeddingModel() == null || gemini.embeddingModel().isBlank()) {
            return "gemini-embedding-2";
        }
        return gemini.embeddingModel().trim();
    }
}
