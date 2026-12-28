/*
 * @citelens-id: CL-ING-DOM-006
 * @citelens-feature: ingestion
 * @citelens-layer: domain
 * @citelens-pattern: ReadModelRecord
 * @citelens-role: 실시간 Paper Import 결과 요약 불변 도메인 모델
 * @citelens-reqs: FR-103
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-DOM-006.md
 * @citelens-depends-on: CL-PPR-DOM-004, CL-PPR-DOM-012, CL-PPR-DOM-013, CL-PPR-DOM-014
 */
package com.citelens.ingestion.domain;

import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.VenueTier;

public record ImportedPaperSummary(
        long paperId,
        boolean created,
        String identifierType,
        String normalizedIdentifier,
        String title,
        Integer publishedYear,
        VenueTier venueTier,
        DomainProfile domainProfile,
        DocumentType documentType,
        ReviewStatus reviewStatus,
        int citationCount,
        int authorsCount,
        boolean embeddingGenerated
) {
    public ImportedPaperSummary withCreatedAndEmbedding(boolean createdFlag, boolean embeddedFlag) {
        return new ImportedPaperSummary(
                paperId, createdFlag, identifierType, normalizedIdentifier, title, publishedYear,
                venueTier, domainProfile, documentType, reviewStatus, citationCount, authorsCount, embeddedFlag
        );
    }

    public ImportedPaperSummary withIdentifier(String type, String normalized) {
        return new ImportedPaperSummary(
                paperId, created, type, normalized, title, publishedYear,
                venueTier, domainProfile, documentType, reviewStatus, citationCount, authorsCount, embeddingGenerated
        );
    }
}
