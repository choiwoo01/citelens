/*
 * @citelens-id: CL-LNS-AIN-005
 * @citelens-feature: lens
 * @citelens-layer: adapter-in
 * @citelens-pattern: RestController
 * @citelens-role: 다중 논문 5축 비교 매트릭스(Diff Lens) REST 컨트롤러
 * @citelens-reqs: FR-403
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AIN-005.md
 * @citelens-depends-on: CL-LNS-AIN-004, CL-LNS-PIN-004
 * @citelens-endpoints: POST /api/v1/lenses/compare
 */
package com.citelens.lens.adapter.in.web;

import com.citelens.lens.application.port.in.ComparePaperLensesUseCase;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lenses")
public class DiffLensController {
    private final ComparePaperLensesUseCase comparePaperLensesUseCase;

    public DiffLensController(ComparePaperLensesUseCase comparePaperLensesUseCase) {
        this.comparePaperLensesUseCase = comparePaperLensesUseCase;
    }

    @PostMapping("/compare")
    public DiffLensResponseDto compare(@RequestBody(required = false) CompareRequestDto request) {
        List<Long> paperIds = request != null ? request.paperIds() : null;
        boolean includeSynthesis = request != null && Boolean.TRUE.equals(request.includeSynthesis());
        boolean enqueueMissing = request != null && Boolean.TRUE.equals(request.enqueueMissing());
        return DiffLensResponseDto.from(comparePaperLensesUseCase.execute(
                new ComparePaperLensesUseCase.Command(paperIds, includeSynthesis, enqueueMissing)
        ));
    }

    public record CompareRequestDto(List<Long> paperIds, Boolean includeSynthesis, Boolean enqueueMissing) {}
}
