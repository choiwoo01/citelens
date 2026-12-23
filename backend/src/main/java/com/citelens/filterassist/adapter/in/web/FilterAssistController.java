/*
 * @citelens-id: CL-FLT-AIN-002
 * @citelens-feature: filterassist
 * @citelens-layer: adapter-in
 * @citelens-pattern: RestController
 * @citelens-role: 자연어 필터 프리셋 추천 및 Dry-Run 미리보기 REST 컨트롤러
 * @citelens-reqs: FR-201, FR-202, FR-203, NFR-01
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-AIN-002.md
 * @citelens-depends-on: CL-FLT-AIN-001, CL-FLT-PIN-001, CL-PPR-DOM-012
 * @citelens-endpoints: POST /api/v1/filter-assist/preview
 */
package com.citelens.filterassist.adapter.in.web;

import com.citelens.filterassist.application.port.in.PreviewFilterPresetsUseCase;
import com.citelens.paper.domain.DomainProfile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/filter-assist")
public class FilterAssistController {
    private final PreviewFilterPresetsUseCase previewUseCase;

    public FilterAssistController(PreviewFilterPresetsUseCase previewUseCase) {
        this.previewUseCase = previewUseCase;
    }

    @PostMapping("/preview")
    public FilterAssistResponseDto preview(@RequestBody FilterAssistRequestDto request) {
        DomainProfile profile = request.domainProfile() == null ? DomainProfile.CS_AI : request.domainProfile();
        boolean peerReviewedOnly = request.peerReviewedOnly() == null || request.peerReviewedOnly();
        var command = new PreviewFilterPresetsUseCase.Command(request.question(), profile, peerReviewedOnly);
        return FilterAssistResponseDto.from(previewUseCase.preview(command));
    }

    public record FilterAssistRequestDto(
            String question,
            DomainProfile domainProfile,
            Boolean peerReviewedOnly
    ) {}
}
