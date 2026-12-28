/*
 * @citelens-id: CL-TRE-APP-003
 * @citelens-feature: dependencytree
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: 철회·우려 논문 하위 1~3홉 폭발 반경 분석 핸들러
 * @citelens-reqs: FR-304
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-APP-003.md
 * @citelens-depends-on: CL-SHR-DOM-001, CL-SHR-DOM-002, CL-SHR-DOM-003, CL-TRE-DOM-012, CL-TRE-PIN-003, CL-TRE-POU-005
 */
package com.citelens.dependencytree.application.service;

import com.citelens.dependencytree.application.port.in.GetRetractionImpactUseCase;
import com.citelens.dependencytree.application.port.out.RetractionImpactQueryPort;
import com.citelens.dependencytree.domain.RetractionImpactReport;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.shared.domain.PaperId;
import org.springframework.stereotype.Service;

@Service
public class GetRetractionImpactHandler implements GetRetractionImpactUseCase {
    private final RetractionImpactQueryPort queryPort;

    public GetRetractionImpactHandler(RetractionImpactQueryPort queryPort) {
        this.queryPort = queryPort;
    }

    @Override
    public RetractionImpactReport execute(PaperId seedPaperId, int maxHops) {
        if (maxHops < 1 || maxHops > 3) {
            throw new DomainException(ErrorCode.INVALID_REQUEST, "hops must be between 1 and 3");
        }
        return queryPort.findImpactReport(seedPaperId, maxHops)
                .orElseThrow(() -> new DomainException(
                        ErrorCode.PAPER_NOT_FOUND,
                        "Seed paper not found for paperId=" + seedPaperId.value()
                ));
    }
}
