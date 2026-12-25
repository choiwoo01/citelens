/*
 * @citelens-id: CL-FLT-AOU-003
 * @citelens-feature: filterassist
 * @citelens-layer: adapter-out
 * @citelens-pattern: RedisCacheAdapter
 * @citelens-role: 필터 추천 질문·Dry-Run 해시 Redis JSON 캐시 및 SET NX 스탬피드 락 어댑터
 * @citelens-reqs: FR-201, FR-202, NFR-01, NFR-05
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-AOU-003.md
 * @citelens-depends-on: CL-FLT-DOM-003, CL-FLT-DOM-005, CL-FLT-POU-003
 */
package com.citelens.filterassist.adapter.out.cache;

import com.citelens.filterassist.application.port.out.FilterAssistCachePort;
import com.citelens.filterassist.domain.FilterAssistPreview;
import com.citelens.filterassist.domain.FilterPresetAst;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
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
public class RedisFilterAssistCacheAdapter implements FilterAssistCachePort {
    private static final Logger log = LoggerFactory.getLogger(RedisFilterAssistCacheAdapter.class);
    private static final Duration QUESTION_TTL = Duration.ofMinutes(30);
    private static final Duration DRY_RUN_TTL = Duration.ofMinutes(5);
    private static final Duration LOCK_TTL = Duration.ofSeconds(3);
    private static final String LOCK_KEY_PREFIX = "citelens:fa:lock:";
    private static final String RELEASE_IF_OWNER_LUA = """
            if redis.call('GET', KEYS[1]) == ARGV[1] then
              return redis.call('DEL', KEYS[1])
            else
              return 0
            end
            """;
    private static final TypeReference<List<FilterPresetAst>> PRESET_LIST_TYPE = new TypeReference<>() {};

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final DefaultRedisScript<Long> releaseLockScript;

    public RedisFilterAssistCacheAdapter(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.releaseLockScript = new DefaultRedisScript<>(RELEASE_IF_OWNER_LUA, Long.class);
    }

    @Override
    public Optional<List<FilterPresetAst>> getQuestionPresets(String questionHash) {
        try {
            String raw = redisTemplate.opsForValue().get("citelens:fa:q:" + questionHash);
            if (raw == null || raw.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(raw, PRESET_LIST_TYPE));
        } catch (Exception ex) {
            log.warn("Filter assist question cache read bypassed: {}", ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    @Override
    public void putQuestionPresets(String questionHash, List<FilterPresetAst> presets) {
        try {
            String json = objectMapper.writeValueAsString(presets);
            redisTemplate.opsForValue().set("citelens:fa:q:" + questionHash, json, QUESTION_TTL);
        } catch (Exception ex) {
            log.warn("Filter assist question cache write bypassed: {}", ex.getClass().getSimpleName());
        }
    }

    @Override
    public Optional<FilterAssistPreview.DryRunMetrics> getDryRun(String dryRunHash) {
        try {
            String raw = redisTemplate.opsForValue().get("citelens:fa:dr:" + dryRunHash);
            if (raw == null || raw.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(raw, FilterAssistPreview.DryRunMetrics.class));
        } catch (Exception ex) {
            log.warn("Filter assist dry-run cache read bypassed: {}", ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    @Override
    public void putDryRun(String dryRunHash, FilterAssistPreview.DryRunMetrics metrics) {
        try {
            String json = objectMapper.writeValueAsString(metrics);
            redisTemplate.opsForValue().set("citelens:fa:dr:" + dryRunHash, json, DRY_RUN_TTL);
        } catch (Exception ex) {
            log.warn("Filter assist dry-run cache write bypassed: {}", ex.getClass().getSimpleName());
        }
    }

    @Override
    public Optional<String> tryAcquireDryRunLock(String dryRunHash) {
        String token = UUID.randomUUID().toString();
        try {
            Boolean acquired = redisTemplate.opsForValue()
                    .setIfAbsent(LOCK_KEY_PREFIX + dryRunHash, token, LOCK_TTL);
            return Boolean.TRUE.equals(acquired) ? Optional.of(token) : Optional.empty();
        } catch (Exception ex) {
            log.warn("Filter assist lock bypassed: {}", ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    @Override
    public boolean releaseDryRunLock(String dryRunHash, String ownerToken) {
        if (ownerToken == null || ownerToken.isBlank()) {
            return false;
        }
        try {
            Long deleted = redisTemplate.execute(
                    releaseLockScript, List.of(LOCK_KEY_PREFIX + dryRunHash), ownerToken
            );
            return deleted != null && deleted == 1L;
        } catch (Exception ex) {
            log.warn("Filter assist lock release bypassed: {}", ex.getClass().getSimpleName());
            return false;
        }
    }
}
