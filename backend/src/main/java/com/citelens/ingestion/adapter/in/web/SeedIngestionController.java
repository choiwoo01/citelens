/*
 * @citelens-id: CL-ING-AIN-002
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-in
 * @citelens-pattern: RestController
 * @citelens-role: seed-60-papers.json 또는 사용자 지정 arXiv ID 수동 적재 트리거 REST 컨트롤러
 * @citelens-reqs: FR-102, FR-501
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AIN-002.md
 * @citelens-depends-on: CL-ING-AIN-001, CL-ING-DOM-001, CL-ING-DOM-003, CL-ING-PIN-001, CL-SHR-CFG-003, CL-SHR-DOM-002, CL-SHR-DOM-003
 * @citelens-endpoints: POST /api/v1/admin/ingest/seed
 */
package com.citelens.ingestion.adapter.in.web;

import com.citelens.ingestion.application.port.in.IngestSeedCorpusUseCase;
import com.citelens.ingestion.domain.IngestionSummary;
import com.citelens.ingestion.domain.SeedCatalog;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/ingest")
public class SeedIngestionController {
    private static final int DEFAULT_MAX_HOPS = 1;
    private static final int DEFAULT_MAX_REFS = 10;

    private final IngestSeedCorpusUseCase ingestSeedCorpusUseCase;
    private final SeedCatalog seedCatalog;
    private final CiteLensRuntimeProperties properties;

    public SeedIngestionController(
            IngestSeedCorpusUseCase ingestSeedCorpusUseCase,
            SeedCatalog seedCatalog,
            CiteLensRuntimeProperties properties
    ) {
        this.ingestSeedCorpusUseCase = ingestSeedCorpusUseCase;
        this.seedCatalog = seedCatalog;
        this.properties = properties;
    }

    @PostMapping("/seed")
    public SeedIngestionResponseDto ingestSeed(
            @RequestBody(required = false) SeedIngestionRequestDto request
    ) {
        if (properties.ingestion() == null || !properties.ingestion().manualTriggerEnabled()) {
            throw new DomainException(ErrorCode.FORBIDDEN, "Manual seed ingestion is disabled");
        }
        SeedIngestionRequestDto req = request != null
                ? request
                : new SeedIngestionRequestDto(null, null, null, null, null);
        int limit = req.limit() != null ? req.limit() : SeedCatalog.MAX_SEED_LIMIT;
        int maxHops = req.maxHops() != null ? req.maxHops() : DEFAULT_MAX_HOPS;
        int maxRefs = req.maxRefsPerPaper() != null ? req.maxRefsPerPaper() : DEFAULT_MAX_REFS;

        List<String> arxivIds;
        List<String> domainsUsed;
        if (req.arxivIds() != null && !req.arxivIds().isEmpty()) {
            arxivIds = validateCustomIds(req.arxivIds());
            domainsUsed = List.of("custom");
        } else {
            SeedCatalog.ResolvedSeeds resolved = seedCatalog.resolve(req.domains(), limit);
            arxivIds = resolved.arxivIds();
            domainsUsed = resolved.domainsUsed();
        }
        IngestionSummary summary = ingestSeedCorpusUseCase.execute(
                new IngestSeedCorpusUseCase.Command(arxivIds, maxHops, maxRefs)
        );
        return SeedIngestionResponseDto.from(arxivIds.size(), summary, domainsUsed);
    }

    private List<String> validateCustomIds(List<String> rawIds) {
        List<String> cleaned = rawIds.stream()
                .filter(id -> id != null && !id.isBlank())
                .map(String::trim)
                .distinct()
                .toList();
        if (cleaned.isEmpty() || cleaned.size() > SeedCatalog.MAX_SEED_LIMIT) {
            throw new IllegalArgumentException(
                    "arxivIds must contain between 1 and " + SeedCatalog.MAX_SEED_LIMIT + " non-blank entries");
        }
        return cleaned;
    }

    public record SeedIngestionRequestDto(
            List<String> domains,
            List<String> arxivIds,
            Integer limit,
            Integer maxHops,
            Integer maxRefsPerPaper
    ) {}
}
