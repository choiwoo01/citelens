/*
 * @citelens-id: CL-ING-AOU-008
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: RedisLuaRateLimiter
 * @citelens-role: Redis Lua 원자적 토큰 버킷 Rate Limiter(장애 시 인메모리 절반 속도 폴백)
 * @citelens-reqs: FR-501, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-008.md
 * @citelens-depends-on: CL-ING-POU-004, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.ingestion.adapter.out.cache;

import com.citelens.ingestion.application.port.out.ExternalRateLimiterPort;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

@Component
public class RedisLuaRateLimiterAdapter implements ExternalRateLimiterPort {
    private static final Logger log = LoggerFactory.getLogger(RedisLuaRateLimiterAdapter.class);
    private static final String KEY_PREFIX = "citelens:rl:";
    private static final String TOKEN_BUCKET_LUA = """
            local key = KEYS[1]
            local capacity = tonumber(ARGV[1])
            local refill_ms = tonumber(ARGV[2])
            local now_ms = tonumber(ARGV[3])
            local tokens = tonumber(redis.call('HGET', key, 'tokens'))
            local last_ms = tonumber(redis.call('HGET', key, 'last_ms'))
            if tokens == nil or last_ms == nil then
              tokens = capacity
              last_ms = now_ms
            end
            local elapsed = math.max(0, now_ms - last_ms)
            local refilled = math.floor(elapsed / refill_ms)
            if refilled > 0 then
              tokens = math.min(capacity, tokens + refilled)
              last_ms = last_ms + (refilled * refill_ms)
            end
            local allowed = 0
            if tokens >= 1 then
              tokens = tokens - 1
              allowed = 1
            end
            redis.call('HSET', key, 'tokens', tokens, 'last_ms', last_ms)
            redis.call('PEXPIRE', key, 120000)
            return allowed
            """;

    private final StringRedisTemplate redisTemplate;
    private final Clock clock;
    private final DefaultRedisScript<Long> script;
    private final ConcurrentHashMap<String, AtomicLong> fallbackLastGrant = new ConcurrentHashMap<>();

    public RedisLuaRateLimiterAdapter(StringRedisTemplate redisTemplate, Clock clock) {
        this.redisTemplate = redisTemplate;
        this.clock = clock;
        this.script = new DefaultRedisScript<>(TOKEN_BUCKET_LUA, Long.class);
    }

    @Override
    public boolean tryAcquire(String sourceKey, int capacity, long refillIntervalMs) {
        long nowMs = clock.millis();
        int safeCap = Math.max(capacity, 1);
        long safeRefill = Math.max(refillIntervalMs, 10L);
        try {
            Long result = redisTemplate.execute(
                    script,
                    List.of(KEY_PREFIX + sourceKey),
                    Integer.toString(safeCap),
                    Long.toString(safeRefill),
                    Long.toString(nowMs)
            );
            return result != null && result == 1L;
        } catch (RuntimeException ex) {
            log.warn("Redis rate limiter unavailable for '{}'; degrading to half-rate local limiter", sourceKey);
            return tryAcquireFallback(sourceKey, safeRefill * 2L, nowMs);
        }
    }

    @Override
    public void acquireBlocking(String sourceKey, int capacity, long refillIntervalMs, long maxWaitMs) {
        long deadline = clock.millis() + Math.max(maxWaitMs, 0L);
        while (!tryAcquire(sourceKey, capacity, refillIntervalMs)) {
            long remaining = deadline - clock.millis();
            if (remaining <= 0L) {
                throw new DomainException(
                        ErrorCode.EXTERNAL_SOURCE_ERROR,
                        "Rate limit wait timeout exceeded for source: " + sourceKey
                );
            }
            sleepQuietly(Math.min(remaining, Math.max(refillIntervalMs / 2L, 25L)));
        }
    }

    private boolean tryAcquireFallback(String sourceKey, long conservativeIntervalMs, long nowMs) {
        AtomicLong last = fallbackLastGrant.computeIfAbsent(sourceKey, k -> new AtomicLong(0L));
        while (true) {
            long prev = last.get();
            if (prev > 0L && (nowMs - prev) < conservativeIntervalMs) {
                return false;
            }
            if (last.compareAndSet(prev, nowMs)) {
                return true;
            }
        }
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new DomainException(ErrorCode.EXTERNAL_SOURCE_ERROR, "Interrupted waiting for rate limit token", ex);
        }
    }
}
