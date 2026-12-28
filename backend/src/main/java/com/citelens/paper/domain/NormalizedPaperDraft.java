/*
 * @citelens-id: CL-PPR-DOM-011
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함)
 * @citelens-reqs: FR-102
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-011.md
 * @citelens-depends-on: CL-PPR-DOM-003, CL-PPR-DOM-004, CL-PPR-DOM-016, CL-PPR-DOM-021
 */
package com.citelens.paper.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record NormalizedPaperDraft(
        String title,
        String abstractText,
        LocalDate publishedDate,
        Integer publishedYear,
        Integer arxivVersion,
        String venueRaw,
        VenueTier venueTier,
        List<String> categories,
        boolean hasCode,
        String primaryRepoUrl,
        boolean isOpenAccess,
        String oaPdfUrl,
        String oaLicense,
        int citationCount,
        int influentialCitationCount,
        BigDecimal citationAcceleration,
        Map<ExternalIdType, String> externalIds,
        List<String> referencedOpenAlexIds,
        PaperIntegrityMetadata integrity,
        List<PaperAuthorDraft> authors
) {
    public NormalizedPaperDraft {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Paper title must not be blank");
        }
        if (externalIds == null || externalIds.isEmpty()) {
            throw new IllegalArgumentException("At least one external ID is required");
        }
        categories = categories == null ? List.of() : List.copyOf(categories);
        externalIds = Map.copyOf(externalIds);
        referencedOpenAlexIds = referencedOpenAlexIds == null ? List.of() : List.copyOf(referencedOpenAlexIds);
        venueTier = venueTier == null ? VenueTier.PREPRINT_ONLY : venueTier;
        citationAcceleration = citationAcceleration == null ? BigDecimal.ZERO : citationAcceleration;
        integrity = integrity == null ? PaperIntegrityMetadata.defaultPreprint() : integrity;
        authors = authors == null ? List.of() : List.copyOf(authors);
    }

    public NormalizedPaperDraft(
            String title, String abstractText, LocalDate publishedDate, Integer publishedYear,
            Integer arxivVersion, String venueRaw, VenueTier venueTier, List<String> categories,
            boolean hasCode, String primaryRepoUrl, boolean isOpenAccess, String oaPdfUrl,
            String oaLicense, int citationCount, int influentialCitationCount,
            BigDecimal citationAcceleration, Map<ExternalIdType, String> externalIds,
            List<String> referencedOpenAlexIds, PaperIntegrityMetadata integrity
    ) {
        this(title, abstractText, publishedDate, publishedYear, arxivVersion, venueRaw, venueTier,
                categories, hasCode, primaryRepoUrl, isOpenAccess, oaPdfUrl, oaLicense, citationCount,
                influentialCitationCount, citationAcceleration, externalIds, referencedOpenAlexIds,
                integrity, List.of());
    }

    public NormalizedPaperDraft(
            String title, String abstractText, LocalDate publishedDate, Integer publishedYear,
            Integer arxivVersion, String venueRaw, VenueTier venueTier, List<String> categories,
            boolean hasCode, String primaryRepoUrl, boolean isOpenAccess, String oaPdfUrl,
            String oaLicense, int citationCount, int influentialCitationCount,
            BigDecimal citationAcceleration, Map<ExternalIdType, String> externalIds,
            List<String> referencedOpenAlexIds
    ) {
        this(title, abstractText, publishedDate, publishedYear, arxivVersion, venueRaw, venueTier,
                categories, hasCode, primaryRepoUrl, isOpenAccess, oaPdfUrl, oaLicense, citationCount,
                influentialCitationCount, citationAcceleration, externalIds, referencedOpenAlexIds,
                PaperIntegrityMetadata.defaultPreprint(), List.of());
    }

    public NormalizedPaperDraft withIntegrity(PaperIntegrityMetadata updated) {
        return new NormalizedPaperDraft(
                title, abstractText, publishedDate, publishedYear, arxivVersion, venueRaw, venueTier,
                categories, hasCode, primaryRepoUrl, isOpenAccess, oaPdfUrl, oaLicense, citationCount,
                influentialCitationCount, citationAcceleration, externalIds, referencedOpenAlexIds,
                updated, authors
        );
    }
}
