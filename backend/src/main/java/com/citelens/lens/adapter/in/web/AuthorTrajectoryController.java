/*
 * @citelens-id: CL-LNS-AIN-007
 * @citelens-feature: lens
 * @citelens-layer: adapter-in
 * @citelens-pattern: RestController
 * @citelens-role: 논문 소속 저자 조회 및 저자 관점 진화 궤적 조회·생성 REST 컨트롤러
 * @citelens-reqs: FR-404
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AIN-007.md
 * @citelens-depends-on: CL-LNS-AIN-006, CL-LNS-DOM-011, CL-LNS-PIN-005, CL-LNS-PIN-006, CL-LNS-PIN-007, CL-SHR-DOM-001, CL-SHR-DOM-002, CL-SHR-DOM-003
 * @citelens-endpoints: GET /api/v1/papers/{paperId}/authors, GET /api/v1/authors/{authorId}/trajectory, POST /api/v1/authors/{authorId}/trajectory/jobs
 */
package com.citelens.lens.adapter.in.web;

import com.citelens.lens.application.port.in.GenerateAuthorTrajectoryUseCase;
import com.citelens.lens.application.port.in.GetAuthorTrajectoryUseCase;
import com.citelens.lens.application.port.in.GetPaperAuthorsUseCase;
import com.citelens.lens.domain.AuthorTrajectory;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.shared.domain.PaperId;
import java.util.Optional;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthorTrajectoryController {
    private final GetPaperAuthorsUseCase getPaperAuthorsUseCase;
    private final GetAuthorTrajectoryUseCase getAuthorTrajectoryUseCase;
    private final GenerateAuthorTrajectoryUseCase generateAuthorTrajectoryUseCase;

    public AuthorTrajectoryController(
            GetPaperAuthorsUseCase getPaperAuthorsUseCase,
            GetAuthorTrajectoryUseCase getAuthorTrajectoryUseCase,
            GenerateAuthorTrajectoryUseCase generateAuthorTrajectoryUseCase
    ) {
        this.getPaperAuthorsUseCase = getPaperAuthorsUseCase;
        this.getAuthorTrajectoryUseCase = getAuthorTrajectoryUseCase;
        this.generateAuthorTrajectoryUseCase = generateAuthorTrajectoryUseCase;
    }

    @GetMapping("/api/v1/papers/{paperId}/authors")
    public AuthorTrajectoryResponseDto.PaperAuthorsResponse getPaperAuthors(@PathVariable long paperId) {
        if (paperId <= 0) {
            throw new DomainException(ErrorCode.INVALID_REQUEST, "paperId must be a positive integer");
        }
        return AuthorTrajectoryResponseDto.fromAuthors(
                paperId, getPaperAuthorsUseCase.execute(new PaperId(paperId))
        );
    }

    @GetMapping("/api/v1/authors/{authorId}/trajectory")
    public ResponseEntity<AuthorTrajectoryResponseDto.TrajectoryResponse> getTrajectory(
            @PathVariable String authorId,
            @RequestParam(required = false) String promptVersion,
            @RequestParam(defaultValue = "false") boolean allowEmpty
    ) {
        Optional<AuthorTrajectory.TrajectoryView> found =
                getAuthorTrajectoryUseCase.execute(authorId, promptVersion);
        if (found.isPresent()) {
            return ResponseEntity.ok(AuthorTrajectoryResponseDto.fromTrajectory(found.get()));
        }
        if (allowEmpty) {
            return ResponseEntity.noContent().build();
        }
        throw new DomainException(
                ErrorCode.AUTHOR_NOT_FOUND, "Author trajectory not found for authorId=" + authorId
        );
    }

    @PostMapping("/api/v1/authors/{authorId}/trajectory/jobs")
    public AuthorTrajectoryResponseDto.TrajectoryResponse generateTrajectory(
            @PathVariable String authorId,
            @RequestBody(required = false) GenerateRequestDto request
    ) {
        boolean forceRefresh = request != null && Boolean.TRUE.equals(request.forceRefresh());
        return AuthorTrajectoryResponseDto.fromTrajectory(
                generateAuthorTrajectoryUseCase.execute(authorId, forceRefresh)
        );
    }

    public record GenerateRequestDto(Boolean forceRefresh) {}
}
