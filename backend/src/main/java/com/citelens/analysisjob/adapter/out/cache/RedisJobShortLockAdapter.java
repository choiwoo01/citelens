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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RedisJobShortLockAdapter implements JobShortLockPort {
    private static final Logger log = LoggerFactory.getLogger(RedisJobShortLockAdapter.class);
    private final StringRedisTemplate redisTemplate;

    public RedisJobShortLockAdapter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean tryAcquire(String lockKey, Duration ttl) {
        try {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", ttl);
            return Boolean.TRUE.equals(acquired);
        } catch (Exception ex) {
            log.warn("Job short-lock bypassed for key={}: {}", lockKey, ex.getClass().getSimpleName());
            return false;
        }
    }

    @Override
    public void release(String lockKey) {
        try {
            redisTemplate.delete(lockKey);
        } catch (Exception ex) {
            log.warn("Job short-lock release bypassed for key={}: {}", lockKey, ex.getClass().getSimpleName());
        }
    }
}
