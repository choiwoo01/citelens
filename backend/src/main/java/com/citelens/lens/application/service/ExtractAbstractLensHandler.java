/*
 * @citelens-id: CL-LNS-APP-002
 * @citelens-feature: lens
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: 멱등 확인 및 외부 LLM 호출(트랜잭션 분리) 기반 초록 관점 추출 핸들러
 * @citelens-reqs: FR-401, FR-502, NFR-03
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-APP-002.md
 * @citelens-depends-on: CL-LNS-DOM-004, CL-LNS-DOM-005, CL-LNS-PIN-002, CL-LNS-POU-001, CL-LNS-POU-002, CL-LNS-POU-003, CL-SHR-CFG-003, CL-SHR-DOM-001, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.lens.application.service;

import com.citelens.lens.application.port.in.ExtractAbstractLensUseCase;
import com.citelens.lens.application.port.out.LensLlmPort;
import com.citelens.lens.application.port.out.LensPaperSourcePort;
import com.citelens.lens.application.port.out.PaperLensRepositoryPort;
import com.citelens.lens.domain.PaperAbstractSnapshot;
import com.citelens.lens.domain.PaperLens;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.shared.domain.PaperId;
import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class ExtractAbstractLensHandler implements ExtractAbstractLensUseCase {
    private final PaperLensRepositoryPort repositoryPort;
    private final LensPaperSourcePort paperSourcePort;
    private final LensLlmPort lensLlmPort;
    private final CiteLensRuntimeProperties properties;
    private final Clock clock;

    public ExtractAbstractLensHandler(
            PaperLensRepositoryPort repositoryPort,
            LensPaperSourcePort paperSourcePort,
            LensLlmPort lensLlmPort,
            CiteLensRuntimeProperties properties,
            Clock clock
    ) {
        this.repositoryPort = repositoryPort;
        this.paperSourcePort = paperSourcePort;
        this.lensLlmPort = lensLlmPort;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public JobReceipt execute(PaperId paperId, String targetMode) {
        String effectiveMode = "FULL_TEXT".equals(targetMode) ? "FULL_TEXT" : "ABSTRACT_FALLBACK";
        int schemaVer = properties.prompt().lensSchemaVersion();
        String promptVer = properties.prompt().lensPromptVersion();

        Optional<JobReceipt> existing = repositoryPort.findCompletedJob(paperId, effectiveMode, schemaVer, promptVer);
        if (existing.isPresent()) {
            return existing.get();
        }

        PaperAbstractSnapshot snapshot = paperSourcePort.findAbstract(paperId)
                .orElseThrow(() -> new DomainException(
                        ErrorCode.PAPER_NOT_FOUND,
                        "Paper with abstract not found for paperId=" + paperId.value()
                ));

        if (!snapshot.reviewStatus().isAllowedForLensExtraction()) {
            throw new DomainException(
                    ErrorCode.INVALID_REQUEST,
                    "Lens analysis is restricted to peer-reviewed papers (current status: "
                            + snapshot.reviewStatus().name() + ")"
            );
        }

        // Intentionally outside @Transactional so DB connections are never held during LLM I/O.
        PaperLens extracted = lensLlmPort.extractAbstractLens(snapshot, schemaVer, promptVer);
        return repositoryPort.saveLensAndCompletedJob(extracted, UUID.randomUUID(), effectiveMode, clock.instant());
    }
}
