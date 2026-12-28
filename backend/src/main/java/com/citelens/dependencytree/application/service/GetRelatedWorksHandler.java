/*
 * @citelens-id: CL-TRE-APP-002
 * @citelens-feature: dependencytree
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: Redis 30분 캐시 및 타임아웃 가드 기반 연관 논문 추천 핸들러
 * @citelens-reqs: FR-304, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-APP-002.md
 * @citelens-depends-on: CL-SHR-DOM-001, CL-SHR-DOM-002, CL-SHR-DOM-003, CL-TRE-DOM-011, CL-TRE-PIN-002, CL-TRE-POU-003, CL-TRE-POU-004
 */
package com.citelens.dependencytree.application.service;

import com.citelens.dependencytree.application.port.in.GetRelatedWorksUseCase;
import com.citelens.dependencytree.application.port.out.RelatedWorksCachePort;
import com.citelens.dependencytree.application.port.out.RelatedWorksQueryPort;
import com.citelens.dependencytree.domain.RelatedWorksResult;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.shared.domain.PaperId;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class GetRelatedWorksHandler implements GetRelatedWorksUseCase {
    private final RelatedWorksQueryPort queryPort;
    private final RelatedWorksCachePort cachePort;

    public GetRelatedWorksHandler(RelatedWorksQueryPort queryPort, RelatedWorksCachePort cachePort) {
        this.queryPort = queryPort;
        this.cachePort = cachePort;
    }

    @Override
    public RelatedWorksResult execute(PaperId seedPaperId, int limit) {
        if (limit < 1 || limit > 15) {
            throw new DomainException(ErrorCode.INVALID_REQUEST, "limit must be between 1 and 15");
        }
        Optional<RelatedWorksResult> cached = cachePort.get(seedPaperId.value(), limit);
        if (cached.isPresent()) {
            return cached.get().withCacheHit(true);
        }
        RelatedWorksResult result = queryPort.findRelatedWorks(seedPaperId, limit)
                .orElseThrow(() -> new DomainException(
                        ErrorCode.PAPER_NOT_FOUND,
                        "Seed paper not found for paperId=" + seedPaperId.value()
                ));
        if (!result.timedOutFallback()) {
            cachePort.put(seedPaperId.value(), limit, result);
        }
        return result;
    }
}
