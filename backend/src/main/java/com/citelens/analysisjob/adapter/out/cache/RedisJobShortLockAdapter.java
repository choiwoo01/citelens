/*
 * @citelens-id: CL-JOB-AOU-002
 * @citelens-feature: analysisjob
 * @citelens-layer: adapter-out
 * @citelens-pattern: RedisLockAdapter
 * @citelens-role: Redis SET NX EX 기반 짧은 등록 선점 락(장애 시 DB Unique 폴백)
 * @citelens-reqs: FR-502, NFR-05
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-AOU-002.md
 * @citelens-depends-on: CL-JOB-POU-002
 */
package com.citelens.analysisjob.adapter.out.cache;

import com.citelens.analysisjob.application.port.out.JobShortLockPort;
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
public class RedisJobShortLockAdapter implements JobShortLockPort {
    private static final Logger log = LoggerFactory.getLogger(RedisJobShortLockAdapter.class);
    private static final String RELEASE_IF_OWNER_LUA = """
            if redis.call('GET', KEYS[1]) == ARGV[1] then
              return redis.call('DEL', KEYS[1])
            else
              return 0
            end
            """;

    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<Long> releaseScript;

    public RedisJobShortLockAdapter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.releaseScript = new DefaultRedisScript<>(RELEASE_IF_OWNER_LUA, Long.class);
    }

    @Override
    public Optional<String> tryAcquire(String lockKey, Duration ttl) {
        String token = UUID.randomUUID().toString();
        try {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(lockKey, token, ttl);
            return Boolean.TRUE.equals(acquired) ? Optional.of(token) : Optional.empty();
        } catch (Exception ex) {
            log.warn("Job short-lock bypassed for key={}: {}", lockKey, ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    @Override
    public boolean release(String lockKey, String ownerToken) {
        if (ownerToken == null || ownerToken.isBlank()) {
            return false;
        }
        try {
            Long deleted = redisTemplate.execute(releaseScript, List.of(lockKey), ownerToken);
            return deleted != null && deleted == 1L;
        } catch (Exception ex) {
            log.warn("Job short-lock release bypassed for key={}: {}", lockKey, ex.getClass().getSimpleName());
            return false;
        }
    }
}
