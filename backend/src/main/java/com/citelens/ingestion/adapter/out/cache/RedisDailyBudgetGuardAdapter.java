/*
 * @citelens-id: CL-ING-AOU-012
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: RedisLuaBudgetGuard
 * @citelens-role: Redis Lua 원자적 일일 예산 가드(citelens:budget:{source}:{yyyyMMdd}, 장애 시 로컬 DailyBudgetTracker 폴백)
 * @citelens-reqs: FR-501, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-012.md
 * @citelens-depends-on: CL-ING-DOM-002, CL-ING-POU-005, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.ingestion.adapter.out.cache;

import com.citelens.ingestion.application.port.out.ExternalBudgetGuardPort;
import com.citelens.ingestion.domain.DailyBudgetTracker;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

@Component
public class RedisDailyBudgetGuardAdapter implements ExternalBudgetGuardPort {
    private static final Logger log = LoggerFactory.getLogger(RedisDailyBudgetGuardAdapter.class);
    private static final String KEY_PREFIX = "citelens:budget:";
    private static final long TTL_SECONDS = 48L * 3600L;
    private static final String BUDGET_CONSUME_LUA = """
            local key = KEYS[1]
            local cost = tonumber(ARGV[1])
            local hard_cap = tonumber(ARGV[2])
            local ttl_sec = tonumber(ARGV[3])
            local current = tonumber(redis.call('GET', key) or '0')
            if (current + cost) > hard_cap then
              return -1
            end
            local updated = redis.call('INCRBY', key, cost)
            redis.call('EXPIRE', key, ttl_sec)
            return updated
            """;

    private final StringRedisTemplate redisTemplate;
    private final Clock clock;
    private final DailyBudgetTracker fallbackTracker;
    private final DefaultRedisScript<Long> consumeScript;

    public RedisDailyBudgetGuardAdapter(
            StringRedisTemplate redisTemplate,
            Clock clock,
            DailyBudgetTracker fallbackTracker
    ) {
        this.redisTemplate = redisTemplate;
        this.clock = clock;
        this.fallbackTracker = fallbackTracker;
        this.consumeScript = new DefaultRedisScript<>(BUDGET_CONSUME_LUA, Long.class);
    }

    @Override
    public boolean consume(String sourceKey, long costMicroUsd) {
        String normalizedSource = normalizeSource(sourceKey);
        if (costMicroUsd < 0L) {
            throw new IllegalArgumentException("Cost must be >= 0");
        }
        String key = buildDailyKey(normalizedSource);
        Long updated;
        try {
            updated = redisTemplate.execute(
                    consumeScript,
                    List.of(key),
                    Long.toString(costMicroUsd),
                    Long.toString(fallbackTracker.hardCapMicroUsd()),
                    Long.toString(TTL_SECONDS)
            );
        } catch (RuntimeException ex) {
            log.warn("Redis daily budget guard unavailable for '{}'; degrading to local DailyBudgetTracker: {}",
                    normalizedSource, ex.getClass().getSimpleName());
            return fallbackTracker.consume(costMicroUsd);
        }
        if (updated == null) {
            log.warn("Redis daily budget guard returned null for '{}'; degrading to local DailyBudgetTracker",
                    normalizedSource);
            return fallbackTracker.consume(costMicroUsd);
        }
        if (updated < 0L) {
            throw new DomainException(
                    ErrorCode.EXTERNAL_BUDGET_EXCEEDED,
                    "Daily external API budget hard cap exceeded for source=" + normalizedSource
            );
        }
        long warnThreshold = fallbackTracker.warnMicroUsd();
        return (updated - costMicroUsd) < warnThreshold && updated >= warnThreshold;
    }

    @Override
    public long currentSpentMicroUsd(String sourceKey) {
        String normalizedSource = normalizeSource(sourceKey);
        String key = buildDailyKey(normalizedSource);
        try {
            String raw = redisTemplate.opsForValue().get(key);
            if (raw == null || raw.isBlank()) {
                return 0L;
            }
            return Long.parseLong(raw.trim());
        } catch (RuntimeException ex) {
            log.warn("Redis daily budget read unavailable for '{}'; returning local fallback spent: {}",
                    normalizedSource, ex.getClass().getSimpleName());
            return fallbackTracker.currentSpentMicroUsd();
        }
    }

    private String normalizeSource(String sourceKey) {
        if (sourceKey == null || sourceKey.isBlank()) {
            throw new IllegalArgumentException("sourceKey must not be blank");
        }
        return sourceKey.trim().toLowerCase(Locale.ROOT);
    }

    private String buildDailyKey(String normalizedSource) {
        String day = LocalDate.now(clock).format(DateTimeFormatter.BASIC_ISO_DATE);
        return KEY_PREFIX + normalizedSource + ":" + day;
    }
}
