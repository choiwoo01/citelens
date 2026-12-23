/*
 * @citelens-id: CL-LNS-AIN-003
 * @citelens-feature: lens
 * @citelens-layer: adapter-in
 * @citelens-pattern: RestController
 * @citelens-role: 저자 관점 5축 조회·본문 비동기 Outbox 등록(202)·초록 동기 분석(200) 컨트롤러
 * @citelens-reqs: FR-401, FR-402, FR-502
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AIN-003.md
 * @citelens-depends-on: CL-JOB-DOM-002, CL-JOB-PIN-001, CL-LNS-AIN-001, CL-LNS-AIN-002, CL-LNS-DOM-004, CL-LNS-PIN-001, CL-LNS-PIN-002, CL-SHR-DOM-001, CL-SHR-DOM-002, CL-SHR-DOM-003
 * @citelens-endpoints: GET /api/v1/papers/{paperId}/lens, POST /api/v1/papers/{paperId}/lens/jobs
 */
package com.citelens.lens.adapter.in.web;

import com.citelens.analysisjob.application.port.in.EnqueueLensAnalysisJobUseCase;
import com.citelens.analysisjob.domain.TargetMode;
import com.citelens.lens.application.port.in.ExtractAbstractLensUseCase;
import com.citelens.lens.application.port.in.GetPaperLensUseCase;
import com.citelens.lens.domain.PaperLens;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.shared.domain.PaperId;
import java.util.Optional;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/papers/{paperId}/lens")
public class PaperLensController {
    private final GetPaperLensUseCase getPaperLensUseCase;
    private final ExtractAbstractLensUseCase extractAbstractLensUseCase;
    private final EnqueueLensAnalysisJobUseCase enqueueLensAnalysisJobUseCase;

    public PaperLensController(
            GetPaperLensUseCase getPaperLensUseCase,
            ExtractAbstractLensUseCase extractAbstractLensUseCase,
            EnqueueLensAnalysisJobUseCase enqueueLensAnalysisJobUseCase
    ) {
        this.getPaperLensUseCase = getPaperLensUseCase;
        this.extractAbstractLensUseCase = extractAbstractLensUseCase;
        this.enqueueLensAnalysisJobUseCase = enqueueLensAnalysisJobUseCase;
    }

    @GetMapping
    public ResponseEntity<PaperLensResponseDto> getLens(
            @PathVariable long paperId,
            @RequestParam(required = false) String promptVersion,
            @RequestParam(defaultValue = "false") boolean allowEmpty
    ) {
        Optional<PaperLens> found = getPaperLensUseCase.execute(new PaperId(paperId), promptVersion);
        if (found.isPresent()) {
            return ResponseEntity.ok(PaperLensResponseDto.from(found.get()));
        }
        if (allowEmpty) {
            return ResponseEntity.noContent().build();
        }
        throw new DomainException(
                ErrorCode.PAPER_NOT_FOUND,
                "Lens analysis not found for paperId=" + paperId
        );
    }

    @PostMapping("/jobs")
    public ResponseEntity<AnalysisJobResponseDto> enqueueAnalysis(
            @PathVariable long paperId,
            @RequestBody(required = false) LensJobRequest request
    ) {
        String targetMode = request != null && request.targetMode() != null
                ? request.targetMode()
                : "FULL_TEXT";
        if ("ABSTRACT_FALLBACK".equals(targetMode)) {
            return ResponseEntity.ok(AnalysisJobResponseDto.from(
                    extractAbstractLensUseCase.execute(new PaperId(paperId), targetMode)
            ));
        }
        var result = enqueueLensAnalysisJobUseCase.enqueue(
                new EnqueueLensAnalysisJobUseCase.Command(new PaperId(paperId), TargetMode.FULL_TEXT)
        );
        AnalysisJobResponseDto dto = AnalysisJobResponseDto.from(result.job());
        return result.alreadyCompleted() ? ResponseEntity.ok(dto) : ResponseEntity.accepted().body(dto);
    }

    record LensJobRequest(String targetMode) {}
}
