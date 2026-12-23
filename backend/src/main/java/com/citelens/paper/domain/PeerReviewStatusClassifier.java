/*
 * @citelens-id: CL-PPR-DOM-017
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: DomainPolicy
 * @citelens-role: 다중 신호(locations 전수·RetractionWatch·DOAJ·CWTS·DBLP) 기반 동료심사 및 문서유형 판정기
 * @citelens-reqs: FR-102, FR-302, NFR-04
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-017.md
 * @citelens-depends-on: CL-PPR-DOM-004, CL-PPR-DOM-013, CL-PPR-DOM-014, CL-PPR-DOM-015
 */
package com.citelens.paper.domain;

import java.util.Locale;
import java.util.Set;

public final class PeerReviewStatusClassifier {
    private static final Set<String> NOISE_TYPES = Set.of("paratext", "erratum", "editorial", "letter");

    public Classification classify(VenueTier venueTier, TrustSignals signals) {
        TrustSignals s = signals == null ? TrustSignals.empty() : signals;
        String oaType = normalize(s.openAlexType());

        if (NOISE_TYPES.contains(oaType)) {
            return new Classification(ReviewStatus.EXCLUDED_NOISE, DocumentType.EXCLUDED_NOISE);
        }

        ReviewStatus integrityOverride = resolveIntegrityOverride(s);
        if (integrityOverride != null) {
            DocumentType docType = resolveDocumentType(venueTier, s, oaType, integrityOverride);
            return new Classification(integrityOverride, docType);
        }

        ReviewStatus status = resolvePeerReviewStatus(venueTier, s);
        DocumentType docType = resolveDocumentType(venueTier, s, oaType, status);
        return new Classification(status, docType);
    }

    private ReviewStatus resolveIntegrityOverride(TrustSignals s) {
        String rw = normalize(s.retractionWatchNature());
        if (!rw.isEmpty()) {
            if (rw.contains("retraction") || rw.contains("withdrawal")) {
                return ReviewStatus.RETRACTED;
            }
            if (rw.contains("expression of concern") || rw.contains("concern")) {
                // Overrides binary OpenAlex is_retracted to prevent false blocking of EoC papers (ADR-008).
                return ReviewStatus.CONCERN_FLAGGED;
            }
            // Corrections/errata notices remain eligible for normal peer-review classification.
            return null;
        }
        return s.openAlexRetracted() ? ReviewStatus.RETRACTED : null;
    }

    private ReviewStatus resolvePeerReviewStatus(VenueTier venueTier, TrustSignals s) {
        String srcType = normalize(s.sourceType());
        boolean publishedVenueType = "journal".equals(srcType) || "conference".equals(srcType);
        boolean hasPeerReviewedEvidence = s.hasPublishedLocation()
                || s.hasAcceptedLocation()
                || s.dblpVerified()
                || s.isInDoaj()
                || s.isCwtsCore()
                || venueTier == VenueTier.TOP_CONF
                || venueTier == VenueTier.TOP_JOURNAL
                || publishedVenueType;

        if (!hasPeerReviewedEvidence) {
            return ReviewStatus.PREPRINT;
        }
        boolean isHighAuthority = venueTier == VenueTier.TOP_CONF
                || venueTier == VenueTier.TOP_JOURNAL
                || s.dblpVerified()
                || s.isInDoaj()
                || s.isCwtsCore();
        return isHighAuthority ? ReviewStatus.VERIFIED_HIGH : ReviewStatus.PEER_REVIEWED;
    }

    private DocumentType resolveDocumentType(
            VenueTier venueTier, TrustSignals s, String oaType, ReviewStatus status
    ) {
        if (status == ReviewStatus.EXCLUDED_NOISE) {
            return DocumentType.EXCLUDED_NOISE;
        }
        if ("review".equals(oaType)) {
            return DocumentType.SURVEY_REVIEW;
        }
        if (s.isWorkshop()) {
            return DocumentType.WORKSHOP;
        }
        String srcType = normalize(s.sourceType());
        if ("conference".equals(srcType) || "conference-paper".equals(oaType)
                || "proceedings-article".equals(oaType) || venueTier == VenueTier.TOP_CONF) {
            return DocumentType.CONFERENCE_MAIN;
        }
        if (status == ReviewStatus.PREPRINT) {
            return DocumentType.PREPRINT;
        }
        return DocumentType.RESEARCH_ARTICLE;
    }

    private String normalize(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }

    public record Classification(ReviewStatus reviewStatus, DocumentType documentType) {}
}
