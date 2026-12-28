/*
 * @citelens-id: CL-LNS-POU-005
 * @citelens-feature: lens
 * @citelens-layer: port-out
 * @citelens-pattern: OutboundPort
 * @citelens-role: Diff Lens 배치 메타/관점 조회 및 SHA-256 종합 캐시 영속 포트
 * @citelens-reqs: FR-403
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-POU-005.md
 * @citelens-depends-on: CL-LNS-DOM-004, CL-LNS-DOM-010, CL-PPR-DOM-014, CL-SHR-DOM-001
 */
package com.citelens.lens.application.port.out;

import com.citelens.lens.domain.DiffLensComparison;
import com.citelens.lens.domain.PaperLens;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.shared.domain.PaperId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface DiffLensRepositoryPort {
    Map<Long, PaperWithLatestLens> loadPapersAndLatestLenses(List<Long> paperIds);

    Optional<DiffLensComparison.DiffSynthesis> findCachedSynthesis(String comparisonHash);

    void saveSynthesis(String comparisonHash, List<Long> sortedPaperIds, DiffLensComparison.DiffSynthesis synthesis);

    record PaperWithLatestLens(
            PaperId paperId, String title, Integer publishedYear, String venueRaw,
            ReviewStatus reviewStatus, PaperLens latestLens
    ) {}
}
