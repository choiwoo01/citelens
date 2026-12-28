/*
 * @citelens-id: CL-TRE-AIN-006
 * @citelens-feature: dependencytree
 * @citelens-layer: adapter-in
 * @citelens-pattern: RestController
 * @citelens-role: 철회·우려 논문 하위 1~3홉 폭발 반경 조회 REST 컨트롤러
 * @citelens-reqs: FR-304
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-AIN-006.md
 * @citelens-depends-on: CL-SHR-DOM-001, CL-TRE-AIN-005, CL-TRE-PIN-003
 * @citelens-endpoints: GET /api/v1/papers/{paperId}/retraction-impact
 */
package com.citelens.dependencytree.adapter.in.web;

import com.citelens.dependencytree.application.port.in.GetRetractionImpactUseCase;
import com.citelens.shared.domain.PaperId;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/papers/{paperId}/retraction-impact")
public class RetractionImpactController {
    private final GetRetractionImpactUseCase getRetractionImpactUseCase;

    public RetractionImpactController(GetRetractionImpactUseCase getRetractionImpactUseCase) {
        this.getRetractionImpactUseCase = getRetractionImpactUseCase;
    }

    @GetMapping
    public RetractionImpactResponseDto getRetractionImpact(
            @PathVariable long paperId,
            @RequestParam(defaultValue = "3") int hops
    ) {
        return RetractionImpactResponseDto.from(getRetractionImpactUseCase.execute(new PaperId(paperId), hops));
    }
}
