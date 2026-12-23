/*
 * @citelens-id: CL-PPR-APP-002
 * @citelens-feature: paper
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: 트랜잭션 외부에서 Gemini Embedding 2로 미생성 논문 벡터를 백필·저장하는 핸들러
 * @citelens-reqs: FR-101, NFR-01, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-APP-002.md
 * @citelens-depends-on: CL-PPR-DOM-019, CL-PPR-PIN-002, CL-PPR-POU-002, CL-PPR-POU-003, CL-SHR-CFG-003, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.paper.application.service;

import com.citelens.paper.application.port.in.BackfillPaperEmbeddingsUseCase;
import com.citelens.paper.application.port.out.PaperVectorSearchPort;
import com.citelens.paper.application.port.out.TextEmbeddingPort;
import com.citelens.paper.domain.EmbeddingVector;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class BackfillPaperEmbeddingsHandler implements BackfillPaperEmbeddingsUseCase {
    private static final int MIN_LIMIT = 1;
    private static final int MAX_LIMIT = 500;

    private final PaperVectorSearchPort vectorSearchPort;
    private final TextEmbeddingPort textEmbeddingPort;
    private final CiteLensRuntimeProperties properties;
    private final Clock clock;

    public BackfillPaperEmbeddingsHandler(
            PaperVectorSearchPort vectorSearchPort,
            TextEmbeddingPort textEmbeddingPort,
            CiteLensRuntimeProperties properties,
            Clock clock
    ) {
        this.vectorSearchPort = vectorSearchPort;
        this.textEmbeddingPort = textEmbeddingPort;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public Result execute(int limit) {
        if (limit < MIN_LIMIT || limit > MAX_LIMIT) {
            throw new DomainException(
                    ErrorCode.INVALID_REQUEST,
                    "limit must be between " + MIN_LIMIT + " and " + MAX_LIMIT
            );
        }
        Instant started = clock.instant();
        String modelName = resolveModelName();
        // Intentionally non-transactional so external Gemini HTTP calls never hold a DB connection.
        List<PaperVectorSearchPort.PaperEmbeddingTarget> targets = vectorSearchPort.findPapersMissingEmbedding(limit);
        int embedded = 0;
        int failed = 0;
        for (PaperVectorSearchPort.PaperEmbeddingTarget target : targets) {
            Optional<EmbeddingVector> vector = textEmbeddingPort.embedDocument(target.title(), target.abstractText());
            if (vector.isPresent()) {
                vectorSearchPort.saveEmbedding(target.paperId(), vector.get(), modelName);
                embedded++;
            } else {
                failed++;
            }
        }
        int remaining = vectorSearchPort.countMissingEmbeddings();
        long elapsedMs = Math.max(0L, Duration.between(started, clock.instant()).toMillis());
        return new Result(targets.size(), embedded, failed, remaining, modelName, elapsedMs);
    }

    private String resolveModelName() {
        var gemini = properties.llm().gemini();
        if (gemini == null || gemini.embeddingModel() == null || gemini.embeddingModel().isBlank()) {
            return "gemini-embedding-2";
        }
        return gemini.embeddingModel().trim();
    }
}
