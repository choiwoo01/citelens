/*
 * @citelens-id: CL-ING-DOM-002
 * @citelens-feature: ingestion
 * @citelens-layer: domain
 * @citelens-pattern: DomainGuard
 * @citelens-role: OpenAlex 일일 크레딧 예산(마이크로달러) 원자적 추적 및 하드캡 차단기
 * @citelens-reqs: FR-501, NFR-03
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-DOM-002.md
 * @citelens-depends-on: CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.ingestion.domain;

import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public final class DailyBudgetTracker {
    private static final BigDecimal MICRO_PER_USD = BigDecimal.valueOf(1_000_000L);
    private final Clock clock;
    private final long warnMicroUsd;
    private final long hardCapMicroUsd;
    private final AtomicReference<LocalDate> activeDay;
    private final AtomicLong spentMicroUsd = new AtomicLong(0L);
    private final AtomicBoolean warnReached = new AtomicBoolean(false);

    public DailyBudgetTracker(Clock clock, BigDecimal warnUsd, BigDecimal hardCapUsd) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.warnMicroUsd = Objects.requireNonNull(warnUsd, "warnUsd must not be null")
                .multiply(MICRO_PER_USD).longValueExact();
        this.hardCapMicroUsd = Objects.requireNonNull(hardCapUsd, "hardCapUsd must not be null")
                .multiply(MICRO_PER_USD).longValueExact();
        if (this.warnMicroUsd > this.hardCapMicroUsd || this.hardCapMicroUsd <= 0L) {
            throw new IllegalArgumentException("Invalid daily budget thresholds");
        }
        this.activeDay = new AtomicReference<>(LocalDate.now(clock));
    }

    public synchronized boolean consume(long costMicroUsd) {
        if (costMicroUsd < 0L) {
            throw new IllegalArgumentException("Cost must be >= 0");
        }
        rollDayIfNeeded();
        long projected = spentMicroUsd.get() + costMicroUsd;
        if (projected > hardCapMicroUsd) {
            throw new DomainException(
                    ErrorCode.EXTERNAL_BUDGET_EXCEEDED,
                    "Daily external API budget hard cap exceeded"
            );
        }
        long updated = spentMicroUsd.addAndGet(costMicroUsd);
        if (updated >= warnMicroUsd && warnReached.compareAndSet(false, true)) {
            return true;
        }
        return false;
    }

    public long currentSpentMicroUsd() {
        rollDayIfNeeded();
        return spentMicroUsd.get();
    }

    public long warnMicroUsd() {
        return warnMicroUsd;
    }

    public long hardCapMicroUsd() {
        return hardCapMicroUsd;
    }

    private void rollDayIfNeeded() {
        LocalDate today = LocalDate.now(clock);
        if (!today.equals(activeDay.get())) {
            activeDay.set(today);
            spentMicroUsd.set(0L);
            warnReached.set(false);
        }
    }
}
