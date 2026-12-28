/*
 * @citelens-id: CL-LNS-APP-005
 * @citelens-feature: lens
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: 논문 소속 저자 목록 조회 핸들러
 * @citelens-reqs: FR-404
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-APP-005.md
 * @citelens-depends-on: CL-LNS-DOM-011, CL-LNS-PIN-005, CL-LNS-POU-007, CL-SHR-DOM-001, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.lens.application.service;

import com.citelens.lens.application.port.in.GetPaperAuthorsUseCase;
import com.citelens.lens.application.port.out.AuthorTrajectoryRepositoryPort;
import com.citelens.lens.domain.AuthorTrajectory;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.shared.domain.PaperId;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class GetPaperAuthorsHandler implements GetPaperAuthorsUseCase {
    private final AuthorTrajectoryRepositoryPort repositoryPort;

    public GetPaperAuthorsHandler(AuthorTrajectoryRepositoryPort repositoryPort) {
        this.repositoryPort = repositoryPort;
    }

    @Override
    public List<AuthorTrajectory.PaperAuthorItem> execute(PaperId paperId) {
        if (!repositoryPort.paperExists(paperId)) {
            throw new DomainException(ErrorCode.PAPER_NOT_FOUND, "Paper not found for paperId=" + paperId.value());
        }
        return repositoryPort.findAuthorsForPaper(paperId);
    }
}
