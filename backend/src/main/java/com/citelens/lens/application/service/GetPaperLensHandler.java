/*
 * @citelens-id: CL-LNS-APP-001
 * @citelens-feature: lens
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: 저장된 저자 관점 조회 유스케이스 핸들러
 * @citelens-reqs: FR-401, FR-402
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-APP-001.md
 * @citelens-depends-on: CL-LNS-DOM-004, CL-LNS-PIN-001, CL-LNS-POU-001, CL-SHR-DOM-001
 */
package com.citelens.lens.application.service;

import com.citelens.lens.application.port.in.GetPaperLensUseCase;
import com.citelens.lens.application.port.out.PaperLensRepositoryPort;
import com.citelens.lens.domain.PaperLens;
import com.citelens.shared.domain.PaperId;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetPaperLensHandler implements GetPaperLensUseCase {
    private final PaperLensRepositoryPort repositoryPort;

    public GetPaperLensHandler(PaperLensRepositoryPort repositoryPort) {
        this.repositoryPort = repositoryPort;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PaperLens> execute(PaperId paperId, String promptVersionOrNull) {
        return repositoryPort.findLatest(paperId, promptVersionOrNull);
    }
}
