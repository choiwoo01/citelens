/*
 * @citelens-id: CL-PPR-DOM-016
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 분야 프로파일·Topics·문서유형·동료심사 상태·FWCI 통합 메타데이터 record
 * @citelens-reqs: FR-101, FR-102, NFR-04
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-016.md
 * @citelens-depends-on: CL-PPR-DOM-012, CL-PPR-DOM-013, CL-PPR-DOM-014, CL-PPR-DOM-015
 */
package com.citelens.paper.domain;

import java.math.BigDecimal;
import java.util.List;

public record PaperIntegrityMetadata(
        DomainProfile domainProfile,
        String primaryField,
        String primarySubfield,
        List<String> topics,
        DocumentType documentType,
        ReviewStatus reviewStatus,
        String retractionReason,
        String retractionNoticeDoi,
        BigDecimal fwci,
        Integer citedByPercentile,
        TrustSignals trustSignals
) {
    public PaperIntegrityMetadata {
        domainProfile = domainProfile == null ? DomainProfile.CS_AI : domainProfile;
        topics = topics == null ? List.of() : List.copyOf(topics);
        documentType = documentType == null ? DocumentType.PREPRINT : documentType;
        reviewStatus = reviewStatus == null ? ReviewStatus.PREPRINT : reviewStatus;
        trustSignals = trustSignals == null ? TrustSignals.empty() : trustSignals;
        if (citedByPercentile != null && (citedByPercentile < 0 || citedByPercentile > 100)) {
            throw new IllegalArgumentException("citedByPercentile out of range: " + citedByPercentile);
        }
    }

    public static PaperIntegrityMetadata defaultPreprint() {
        return new PaperIntegrityMetadata(
                DomainProfile.CS_AI, null, null, List.of(),
                DocumentType.PREPRINT, ReviewStatus.PREPRINT,
                null, null, null, null, TrustSignals.empty()
        );
    }

    public PaperIntegrityMetadata withClassification(
            ReviewStatus status, DocumentType type, TrustSignals signals, String reason, String noticeDoi
    ) {
        return new PaperIntegrityMetadata(
                domainProfile, primaryField, primarySubfield, topics,
                type, status, reason, noticeDoi, fwci, citedByPercentile, signals
        );
    }
}
