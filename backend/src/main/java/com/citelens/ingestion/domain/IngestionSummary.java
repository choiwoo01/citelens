/*
 * @citelens-id: CL-ING-DOM-001
 * @citelens-feature: ingestion
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 시드 적재 배치 실행 결과 요약 불변 record
 * @citelens-reqs: FR-102, FR-501
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-DOM-001.md
 * @citelens-depends-on: none
 */
package com.citelens.ingestion.domain;

public record IngestionSummary(
        int papersProcessed,
        int papersUpserted,
        int edgesUpserted,
        long elapsedMillis
) {}
