/*
 * @citelens-id: CL-LNS-AOU-010
 * @citelens-feature: lens
 * @citelens-layer: adapter-out
 * @citelens-pattern: DistributedBudgetGuard
 * @citelens-role: Redis Lua 원자 월간 Gemini 예산 가드(citelens:budget:gemini:{yyyyMM}, 장애 시 인메모리 폴백)
 * @citelens-reqs: FR-403, FR-404, NFR-03
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AOU-010.md
 * @citelens-depends-on: CL-LNS-POU-010, CL-SHR-CFG-003, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.lens.adapter.out.cache;

import com.citelens.lens.application.port.out.GeminiMonthlyBudgetGuardPort;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

@Component
public class RedisGeminiBudgetGuardAdapter implements GeminiMonthlyBudgetGuardPort {
    private static final Logger log = LoggerFactory.getLogger(RedisGeminiBudgetGuardAdapter.class);
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyyMM");
    private static final long TTL_SECONDS = 40L * 24 * 3600;
    private static final BigDecimal MICRO_PER_USD = BigDecimal.valueOf(1_000_000L);
    private static final DefaultRedisScript<Long> RESERVE_SCRIPT = new DefaultRedisScript<>("""
            local cur = tonumber(redis.call('GET', KEYS[1]) or '0')
            local cost = tonumber(ARGV[1])
            local cap = tonumber(ARGV[2])
            if cur + cost > cap then
                return -1
            end
            local nextVal = redis.call('INCRBY', KEYS[1], cost)
            redis.call('EXPIRE', KEYS[1], tonumber(ARGV[3]))
            return nextVal
            """, Long.class);

    private final StringRedisTemplate redisTemplate;
    private final Clock clock;
    private final long hardCapMicroUsd;
    private final AtomicLong localFallbackSpent = new AtomicLong();
    private volatile String localFallbackMonth = "";

    public RedisGeminiBudgetGuardAdapter(
            StringRedisTemplate redisTemplate, Clock clock, CiteLensRuntimeProperties properties
    ) {
        this.redisTemplate = redisTemplate;
        this.clock = clock;
        BigDecimal capUsd = properties.llm() != null && properties.llm().gemini() != null
                && properties.llm().gemini().monthlyBudgetHardCapUsd() != null
                ? properties.llm().gemini().monthlyBudgetHardCapUsd()
                : new BigDecimal("9.50");
        this.hardCapMicroUsd = capUsd.multiply(MICRO_PER_USD).longValue();
    }

    @Override
    public void reserveMicroUsd(long costMicroUsd) {
        if (costMicroUsd <= 0) {
            return;
        }
        String month = LocalDate.now(clock).format(MONTH_FMT);
        String key = "citelens:budget:gemini:" + month;
        try {
            Long result = redisTemplate.execute(
                    RESERVE_SCRIPT, List.of(key),
                    String.valueOf(costMicroUsd), String.valueOf(hardCapMicroUsd), String.valueOf(TTL_SECONDS)
            );
            if (result != null && result == -1L) {
                throw new DomainException(
                        ErrorCode.EXTERNAL_BUDGET_EXCEEDED,
                        "Gemini monthly budget hard cap reached for " + month
                );
            }
        } catch (DomainException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.warn("Redis Gemini budget guard unavailable; falling back to local counter: {}",
                    ex.getClass().getSimpleName());
            reserveLocalFallback(month, costMicroUsd);
        }
    }

    private void reserveLocalFallback(String month, long costMicroUsd) {
        synchronized (this) {
            if (!month.equals(localFallbackMonth)) {
                localFallbackMonth = month;
                localFallbackSpent.set(0L);
            }
            if (localFallbackSpent.get() + costMicroUsd > hardCapMicroUsd) {
                throw new DomainException(
                        ErrorCode.EXTERNAL_BUDGET_EXCEEDED,
                        "Gemini monthly budget hard cap reached (local fallback) for " + month
                );
            }
            localFallbackSpent.addAndGet(costMicroUsd);
        }
    }
}
