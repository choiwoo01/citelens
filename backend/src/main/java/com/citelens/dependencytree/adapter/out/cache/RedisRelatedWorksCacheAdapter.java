/*
 * @citelens-id: CL-TRE-AOU-004
 * @citelens-feature: dependencytree
 * @citelens-layer: adapter-out
 * @citelens-pattern: RedisCacheAdapter
 * @citelens-role: 연관 논문 추천 결과 Redis JSON 캐시 어댑터(TTL 30분, 장애 시 Bypass)
 * @citelens-reqs: FR-304, NFR-02, NFR-05
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-AOU-004.md
 * @citelens-depends-on: CL-TRE-DOM-011, CL-TRE-POU-004
 */
package com.citelens.dependencytree.adapter.out.cache;

import com.citelens.dependencytree.application.port.out.RelatedWorksCachePort;
import com.citelens.dependencytree.domain.RelatedWorksResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RedisRelatedWorksCacheAdapter implements RelatedWorksCachePort {
    private static final Logger log = LoggerFactory.getLogger(RedisRelatedWorksCacheAdapter.class);
    private static final Duration CACHE_TTL = Duration.ofMinutes(30);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisRelatedWorksCacheAdapter(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<RelatedWorksResult> get(long seedPaperId, int limit) {
        try {
            String raw = redisTemplate.opsForValue().get(cacheKey(seedPaperId, limit));
            if (raw == null || raw.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(raw, RelatedWorksResult.class));
        } catch (Exception ex) {
            log.warn("Related works cache read bypassed for seed={}: {}", seedPaperId, ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    @Override
    public void put(long seedPaperId, int limit, RelatedWorksResult result) {
        if (result == null || result.timedOutFallback()) {
            return;
        }
        try {
            String json = objectMapper.writeValueAsString(result);
            redisTemplate.opsForValue().set(cacheKey(seedPaperId, limit), json, CACHE_TTL);
        } catch (Exception ex) {
            log.warn("Related works cache write bypassed for seed={}: {}", seedPaperId, ex.getClass().getSimpleName());
        }
    }

    private String cacheKey(long seedPaperId, int limit) {
        return "citelens:related:v1:" + seedPaperId + ":" + limit;
    }
}
