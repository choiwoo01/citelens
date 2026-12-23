/*
 * @citelens-id: CL-LNS-POU-001
 * @citelens-feature: lens
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: 저자 관점 및 완료 작업 레코드 영속화 포트
 * @citelens-reqs: FR-401, FR-402, FR-502
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-POU-001.md
 * @citelens-depends-on: CL-LNS-DOM-004, CL-LNS-PIN-002, CL-SHR-DOM-001
 */
package com.citelens.lens.application.port.out;

import com.citelens.lens.application.port.in.ExtractAbstractLensUseCase;
import com.citelens.lens.domain.PaperLens;
import com.citelens.shared.domain.PaperId;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PaperLensRepositoryPort {
    Optional<PaperLens> findLatest(PaperId paperId, String promptVersionOrNull);

    void saveLens(PaperLens lens);

    Optional<ExtractAbstractLensUseCase.JobReceipt> findCompletedJob(
            PaperId paperId,
            String targetMode,
            int schemaVersion,
            String promptVersion
    );

    ExtractAbstractLensUseCase.JobReceipt saveLensAndCompletedJob(
            PaperLens lens,
            UUID jobId,
            String targetMode,
            Instant now
    );
}
