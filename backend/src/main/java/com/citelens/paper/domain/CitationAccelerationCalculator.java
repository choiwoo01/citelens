/*
 * @citelens-id: CL-PPR-DOM-006
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: DomainPolicy
 * @citelens-role: 라플라스 스무딩 기반 최근 피인용 가속도 계산기
 * @citelens-reqs: FR-101, FR-102
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-006.md
 * @citelens-depends-on: none
 */
package com.citelens.paper.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class CitationAccelerationCalculator {
    public BigDecimal calculate(int recent12mCitations, int activeRecentMonths, int prev12mCitations) {
        int safeRecent = Math.max(0, recent12mCitations);
        int safePrev = Math.max(0, prev12mCitations);
        int clampedMonths = Math.max(1, Math.min(12, activeRecentMonths));
        double recentRate = (safeRecent + 1.0) / clampedMonths;
        double prevRate = (safePrev + 1.0) / 12.0;
        double acceleration = recentRate - prevRate;
        return BigDecimal.valueOf(acceleration).setScale(3, RoundingMode.HALF_UP);
    }
}
