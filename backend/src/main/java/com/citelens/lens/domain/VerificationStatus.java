/*
 * @citelens-id: CL-LNS-DOM-002
 * @citelens-feature: lens
 * @citelens-layer: domain
 * @citelens-pattern: SealedResultType
 * @citelens-role: 관점 축 검증 결과(Verified | OmittedUnverified) sealed interface
 * @citelens-reqs: FR-401, FR-402, NFR-04
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-DOM-002.md
 * @citelens-depends-on: none
 */
package com.citelens.lens.domain;

public sealed interface VerificationStatus
        permits VerificationStatus.Verified, VerificationStatus.OmittedUnverified {

    record Verified(double matchScore) implements VerificationStatus {
        public Verified {
            if (Double.isNaN(matchScore) || matchScore < 0.0 || matchScore > 1.0) {
                throw new IllegalArgumentException("matchScore must be in [0.0, 1.0]");
            }
        }
    }

    record OmittedUnverified(String reason) implements VerificationStatus {}
}
