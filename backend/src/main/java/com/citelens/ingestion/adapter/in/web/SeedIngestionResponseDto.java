/*
 * @citelens-id: CL-ING-AIN-001
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-in
 * @citelens-pattern: ResponseDtoRecord
 * @citelens-role: 수동 시드 적재 REST 응답 불변 record DTO 및 명시적 Mapper
 * @citelens-reqs: FR-102, FR-501
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AIN-001.md
 * @citelens-depends-on: CL-ING-DOM-001
 */
package com.citelens.ingestion.adapter.in.web;

import com.citelens.ingestion.domain.IngestionSummary;
import java.util.List;

public record SeedIngestionResponseDto(
        int seedCount,
        int papersProcessed,
        int papersUpserted,
        int edgesUpserted,
        long elapsedMillis,
        List<String> domainsUsed
) {
    public static SeedIngestionResponseDto from(
            int seedCount, IngestionSummary summary, List<String> domainsUsed
    ) {
        return new SeedIngestionResponseDto(
                seedCount,
                summary.papersProcessed(),
                summary.papersUpserted(),
                summary.edgesUpserted(),
                summary.elapsedMillis(),
                List.copyOf(domainsUsed)
        );
    }
}
