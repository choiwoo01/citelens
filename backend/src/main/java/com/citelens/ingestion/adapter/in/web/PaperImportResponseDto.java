/*
 * @citelens-id: CL-ING-AIN-004
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-in
 * @citelens-pattern: ResponseDto
 * @citelens-role: 실시간 Paper Import REST 응답 불변 record DTO
 * @citelens-reqs: FR-103
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AIN-004.md
 * @citelens-depends-on: CL-ING-DOM-006
 */
package com.citelens.ingestion.adapter.in.web;

import com.citelens.ingestion.domain.ImportedPaperSummary;

public record PaperImportResponseDto(
        long paperId,
        boolean created,
        String identifierType,
        String normalizedIdentifier,
        String title,
        Integer publishedYear,
        String venueTier,
        String domainProfile,
        String documentType,
        String reviewStatus,
        int citationCount,
        int authorsCount,
        boolean embeddingGenerated
) {
    public static PaperImportResponseDto from(ImportedPaperSummary s) {
        return new PaperImportResponseDto(
                s.paperId(), s.created(), s.identifierType(), s.normalizedIdentifier(),
                s.title(), s.publishedYear(), s.venueTier().name(), s.domainProfile().name(),
                s.documentType().name(), s.reviewStatus().name(), s.citationCount(),
                s.authorsCount(), s.embeddingGenerated()
        );
    }
}
