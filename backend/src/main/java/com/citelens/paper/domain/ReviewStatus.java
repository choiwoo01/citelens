/*
 * @citelens-id: CL-PPR-DOM-014
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: ValueEnum
 * @citelens-role: 동료심사 및 사후 철회 신뢰성 등급 상태 열거형
 * @citelens-reqs: FR-101, FR-102, FR-302, FR-401, NFR-04
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-014.md
 * @citelens-depends-on: none
 */
package com.citelens.paper.domain;

public enum ReviewStatus {
    VERIFIED_HIGH,
    PEER_REVIEWED,
    CONCERN_FLAGGED,
    PREPRINT,
    RETRACTED,
    EXCLUDED_NOISE;

    public boolean isPeerReviewedStrict() {
        return this == VERIFIED_HIGH || this == PEER_REVIEWED;
    }

    public boolean isVisibleWithPeerReview() {
        return this == VERIFIED_HIGH || this == PEER_REVIEWED || this == CONCERN_FLAGGED;
    }

    public boolean isAllowedForLensExtraction() {
        return isVisibleWithPeerReview();
    }
}
