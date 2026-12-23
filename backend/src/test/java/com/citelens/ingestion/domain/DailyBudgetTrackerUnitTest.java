package com.citelens.ingestion.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class DailyBudgetTrackerUnitTest {

    @Test
    void warnsAtSoftCapBlocksAtHardCapAndRollsOverNextDay() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-23T12:00:00Z"));
        DailyBudgetTracker tracker = new DailyBudgetTracker(
                clock, new BigDecimal("0.80"), new BigDecimal("0.95"));

        assertThat(tracker.consume(500_000L)).isFalse();
        assertThat(tracker.consume(300_000L)).isTrue();  // crossed $0.80 WARN once
        assertThat(tracker.consume(100_000L)).isFalse(); // already warned

        assertThatThrownBy(() -> tracker.consume(100_000L)) // would hit $1.00 > $0.95
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(ErrorCode.EXTERNAL_BUDGET_EXCEEDED);

        clock.setInstant(Instant.parse("2026-12-24T00:01:00Z"));
        assertThat(tracker.currentSpentMicroUsd()).isZero();
        assertThat(tracker.consume(100_000L)).isFalse();
    }

    private static final class MutableClock extends Clock {
        private final AtomicReference<Instant> current;

        MutableClock(Instant initial) {
            this.current = new AtomicReference<>(initial);
        }

        void setInstant(Instant next) {
            this.current.set(next);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current.get();
        }
    }
}
