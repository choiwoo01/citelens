/*
 * @citelens-id: CL-TRE-AIN-004
 * @citelens-feature: dependencytree
 * @citelens-layer: adapter-in
 * @citelens-pattern: RestController
 * @citelens-role: Co-citation(Prior) 및 Bibliographic Coupling(Derivative) 연관 논문 조회 REST 컨트롤러
 * @citelens-reqs: FR-304
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-AIN-004.md
 * @citelens-depends-on: CL-SHR-DOM-001, CL-TRE-AIN-003, CL-TRE-PIN-002
 * @citelens-endpoints: GET /api/v1/papers/{paperId}/related-works
 */
package com.citelens.dependencytree.adapter.in.web;

import com.citelens.dependencytree.application.port.in.GetRelatedWorksUseCase;
import com.citelens.shared.domain.PaperId;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/papers/{paperId}/related-works")
public class RelatedWorksController {
    private final GetRelatedWorksUseCase getRelatedWorksUseCase;

    public RelatedWorksController(GetRelatedWorksUseCase getRelatedWorksUseCase) {
        this.getRelatedWorksUseCase = getRelatedWorksUseCase;
    }

    @GetMapping
    public RelatedWorksResponseDto getRelatedWorks(
            @PathVariable long paperId,
            @RequestParam(defaultValue = "15") int limit
    ) {
        return RelatedWorksResponseDto.from(getRelatedWorksUseCase.execute(new PaperId(paperId), limit));
    }
}
