/*
 * @citelens-id: CL-FLT-PIN-001
 * @citelens-feature: filterassist
 * @citelens-layer: port-in
 * @citelens-pattern: InboundPort
 * @citelens-role: 자연어 필터 프리셋 추천·Dry-Run·자동 완화 유스케이스 인바운드 포트
 * @citelens-reqs: FR-201, FR-202, FR-203
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-PIN-001.md
 * @citelens-depends-on: CL-FLT-DOM-005, CL-PPR-DOM-012
 */
package com.citelens.filterassist.application.port.in;

import com.citelens.filterassist.domain.FilterAssistPreview;
import com.citelens.paper.domain.DomainProfile;

public interface PreviewFilterPresetsUseCase {
    record Command(String question, DomainProfile domainProfile, boolean peerReviewedOnly) {}

    FilterAssistPreview preview(Command command);
}
