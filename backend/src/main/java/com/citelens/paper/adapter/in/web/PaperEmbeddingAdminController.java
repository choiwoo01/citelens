/*
 * @citelens-id: CL-PPR-AIN-003
 * @citelens-feature: paper
 * @citelens-layer: adapter-in
 * @citelens-pattern: RestController
 * @citelens-role: 미생성 논문 pgvector 임베딩 배치 백필 수동 트리거 REST 컨트롤러
 * @citelens-reqs: FR-101, NFR-03
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-AIN-003.md
 * @citelens-depends-on: CL-PPR-PIN-002, CL-SHR-CFG-003, CL-SHR-DOM-002, CL-SHR-DOM-003
 * @citelens-endpoints: POST /api/v1/admin/embeddings/backfill
 */
package com.citelens.paper.adapter.in.web;

import com.citelens.paper.application.port.in.BackfillPaperEmbeddingsUseCase;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/embeddings")
public class PaperEmbeddingAdminController {
    private static final int DEFAULT_BATCH_LIMIT = 50;

    private final BackfillPaperEmbeddingsUseCase backfillUseCase;
    private final CiteLensRuntimeProperties properties;

    public PaperEmbeddingAdminController(
            BackfillPaperEmbeddingsUseCase backfillUseCase,
            CiteLensRuntimeProperties properties
    ) {
        this.backfillUseCase = backfillUseCase;
        this.properties = properties;
    }

    @PostMapping("/backfill")
    public BackfillPaperEmbeddingsUseCase.Result backfill(
            @RequestBody(required = false) BackfillRequest request
    ) {
        if (properties.ingestion() == null || !properties.ingestion().manualTriggerEnabled()) {
            throw new DomainException(ErrorCode.FORBIDDEN, "Manual embedding backfill is disabled");
        }
        int limit = request != null && request.limit() != null ? request.limit() : DEFAULT_BATCH_LIMIT;
        return backfillUseCase.execute(limit);
    }

    public record BackfillRequest(Integer limit) {}
}
