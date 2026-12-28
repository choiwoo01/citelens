/*
 * @citelens-id: CL-LNS-AOU-009
 * @citelens-feature: lens
 * @citelens-layer: adapter-out
 * @citelens-pattern: DistributedLockAdapter
 * @citelens-role: UUID 소유자 토큰 + Lua 원자 해제 기반 Redis Single-Flight 락 어댑터
 * @citelens-reqs: FR-403, FR-404, NFR-03
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AOU-009.md
 * @citelens-depends-on: CL-LNS-POU-009
 */
package com.citelens.lens.adapter.out.cache;

import com.citelens.lens.application.port.out.LensSingleFlightLockPort;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

@Component
public class RedisLensSingleFlightLockAdapter implements LensSingleFlightLockPort {
    private static final Logger log = LoggerFactory.getLogger(RedisLensSingleFlightLockAdapter.class);
    private static final DefaultRedisScript<Long> RELEASE_IF_OWNER_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('GET', KEYS[1]) == ARGV[1] then return redis.call('DEL', KEYS[1]) else return 0 end",
            Long.class
    );
    private final StringRedisTemplate redisTemplate;

    public RedisLensSingleFlightLockAdapter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public Optional<String> tryAcquire(String lockKey, Duration ttl) {
        String token = UUID.randomUUID().toString();
        try {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(lockKey, token, ttl);
            return Boolean.TRUE.equals(acquired) ? Optional.of(token) : Optional.empty();
        } catch (RuntimeException ex) {
            log.warn("Redis single-flight lock unavailable for key={}: {}", lockKey, ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    @Override
    public void release(String lockKey, String ownerToken) {
        if (ownerToken == null || ownerToken.isBlank()) {
            return;
        }
        try {
            redisTemplate.execute(RELEASE_IF_OWNER_SCRIPT, List.of(lockKey), ownerToken);
        } catch (RuntimeException ex) {
            log.warn("Redis single-flight lock release failed for key={}: {}", lockKey, ex.getClass().getSimpleName());
        }
    }
}
