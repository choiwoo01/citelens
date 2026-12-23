/*
 * @citelens-id: CL-PPR-DOM-015
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 다중 학술 소스 신뢰성 판별 원시 신호 불변 record
 * @citelens-reqs: FR-102, NFR-04
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-015.md
 * @citelens-depends-on: none
 */
package com.citelens.paper.domain;

public record TrustSignals(
        boolean hasPublishedLocation,
        boolean hasAcceptedLocation,
        boolean dblpVerified,
        boolean isInDoaj,
        boolean isCwtsCore,
        String coreRank,
        boolean isWorkshop,
        String sourceType,
        String openAlexType,
        boolean openAlexRetracted,
        String retractionWatchNature
) {
    public static TrustSignals empty() {
        return new TrustSignals(false, false, false, false, false, null, false, null, null, false, null);
    }

    public TrustSignals withRetractionWatch(String nature) {
        return new TrustSignals(
                hasPublishedLocation, hasAcceptedLocation, dblpVerified, isInDoaj, isCwtsCore,
                coreRank, isWorkshop, sourceType, openAlexType, openAlexRetracted, nature
        );
    }

    public TrustSignals withDoajVerified(boolean verified) {
        return new TrustSignals(
                hasPublishedLocation, hasAcceptedLocation, dblpVerified, isInDoaj || verified, isCwtsCore,
                coreRank, isWorkshop, sourceType, openAlexType, openAlexRetracted, retractionWatchNature
        );
    }
}
