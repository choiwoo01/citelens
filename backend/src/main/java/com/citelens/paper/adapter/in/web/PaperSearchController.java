/*
 * @citelens-id: CL-PPR-AIN-002
 * @citelens-feature: paper
 * @citelens-layer: adapter-in
 * @citelens-pattern: RestController
 * @citelens-role: 고급 필터·분야 프로파일·동료심사·Keyset 페이징 논문 검색 REST 컨트롤러
 * @citelens-reqs: FR-101, NFR-01
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-AIN-002.md
 * @citelens-depends-on: CL-PPR-AIN-001, CL-PPR-DOM-004, CL-PPR-DOM-007, CL-PPR-DOM-008, CL-PPR-DOM-009, CL-PPR-DOM-012, CL-PPR-DOM-013, CL-PPR-PIN-001
 * @citelens-endpoints: GET /api/v1/papers
 */
package com.citelens.paper.adapter.in.web;

import com.citelens.paper.application.port.in.SearchPapersUseCase;
import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.KeysetCursor;
import com.citelens.paper.domain.PaperFilterCriteria;
import com.citelens.paper.domain.PaperSortBy;
import com.citelens.paper.domain.VenueTier;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/papers")
public class PaperSearchController {
    private final SearchPapersUseCase searchPapersUseCase;

    public PaperSearchController(SearchPapersUseCase searchPapersUseCase) {
        this.searchPapersUseCase = searchPapersUseCase;
    }

    @GetMapping
    public PaperSearchResponseDto searchPapers(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String categories,
            @RequestParam(required = false) String venueTiers,
            @RequestParam(required = false) Integer yearFrom,
            @RequestParam(required = false) Integer yearTo,
            @RequestParam(required = false) Boolean hasCode,
            @RequestParam(required = false) Integer minCitations,
            @RequestParam(required = false) DomainProfile domainProfile,
            @RequestParam(defaultValue = "true") boolean peerReviewedOnly,
            @RequestParam(defaultValue = "true") boolean excludeRetracted,
            @RequestParam(required = false) String documentTypes,
            @RequestParam(required = false) BigDecimal minFwci,
            @RequestParam(required = false) String topics,
            @RequestParam(defaultValue = "CITATION_ACCELERATION") PaperSortBy sortBy,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(defaultValue = "false") boolean hybrid
    ) {
        PaperFilterCriteria criteria = new PaperFilterCriteria(
                query,
                splitCsv(categories),
                splitVenueTiers(venueTiers),
                yearFrom,
                yearTo,
                hasCode,
                minCitations,
                domainProfile,
                peerReviewedOnly,
                excludeRetracted,
                splitDocumentTypes(documentTypes),
                minFwci,
                splitCsv(topics),
                sortBy,
                cursor != null && !cursor.isBlank() ? KeysetCursor.decode(cursor) : null,
                limit,
                hybrid
        );
        SearchPapersUseCase.Result result = searchPapersUseCase.execute(criteria);
        return PaperSearchResponseDto.from(result.items(), result.nextCursor(), result.hasNext(), result.searchMode());
    }

    private List<String> splitCsv(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private List<VenueTier> splitVenueTiers(String raw) {
        return splitCsv(raw).stream().map(VenueTier::valueOf).toList();
    }

    private List<DocumentType> splitDocumentTypes(String raw) {
        return splitCsv(raw).stream().map(DocumentType::valueOf).toList();
    }
}
