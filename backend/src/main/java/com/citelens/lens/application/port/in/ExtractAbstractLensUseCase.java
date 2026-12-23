/*
 * @citelens-id: CL-LNS-PIN-002
 * @citelens-feature: lens
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: 초록 기반 5축 저자 관점 추출 작업 실행(v1.0 동기 Baseline) 유스케이스 포트
 * @citelens-reqs: FR-401, FR-502
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-PIN-002.md
 * @citelens-depends-on: CL-SHR-DOM-001
 */
package com.citelens.lens.application.port.in;

import com.citelens.shared.domain.PaperId;
import java.time.Instant;
import java.util.UUID;

public interface ExtractAbstractLensUseCase {
    JobReceipt execute(PaperId paperId, String targetMode);

    record JobReceipt(
            UUID jobId,
            long paperId,
            String targetMode,
            int schemaVersion,
            String promptVersion,
            String status,
            int retryCount,
            String lastErrorCode,
            Instant createdAt,
            Instant updatedAt
    ) {}
}
