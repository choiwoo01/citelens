/*
 * @citelens-id: CL-TRE-AOU-002
 * @citelens-feature: dependencytree
 * @citelens-layer: adapter-out
 * @citelens-pattern: RedisCacheAdapter
 * @citelens-role: 의존성 트리 서브그래프 Redis JSON 캐시 어댑터(장애 시 Bypass)
 * @citelens-reqs: FR-301, NFR-02, NFR-05
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-AOU-002.md
 * @citelens-depends-on: CL-TRE-DOM-004, CL-TRE-DOM-006, CL-TRE-POU-002
 */
package com.citelens.dependencytree.adapter.out.cache;

import com.citelens.dependencytree.application.port.out.DependencyTreeCachePort;
import com.citelens.dependencytree.domain.DependencyTreeGraph;
import com.citelens.dependencytree.domain.TreeDirection;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RedisDependencyTreeCacheAdapter implements DependencyTreeCachePort {
    private static final Logger log = LoggerFactory.getLogger(RedisDependencyTreeCacheAdapter.class);
    private static final Duration CACHE_TTL = Duration.ofMinutes(10);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisDependencyTreeCacheAdapter(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<DependencyTreeGraph> get(long seedPaperId, int hops, int maxNodes, TreeDirection direction) {
        try {
            String raw = redisTemplate.opsForValue().get(cacheKey(seedPaperId, hops, maxNodes, direction));
            if (raw == null || raw.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(raw, DependencyTreeGraph.class));
        } catch (Exception ex) {
            log.warn("Dependency tree cache read bypassed for seed={}: {}", seedPaperId, ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    @Override
    public void put(long seedPaperId, int hops, int maxNodes, TreeDirection direction, DependencyTreeGraph graph) {
        try {
            String json = objectMapper.writeValueAsString(graph);
            redisTemplate.opsForValue().set(cacheKey(seedPaperId, hops, maxNodes, direction), json, CACHE_TTL);
        } catch (Exception ex) {
            log.warn("Dependency tree cache write bypassed for seed={}: {}", seedPaperId, ex.getClass().getSimpleName());
        }
    }

    private String cacheKey(long seedPaperId, int hops, int maxNodes, TreeDirection direction) {
        TreeDirection dir = direction == null ? TreeDirection.BACKWARD : direction;
        return "citelens:tree:v3:" + seedPaperId + ":" + dir.name() + ":" + hops + ":" + maxNodes;
    }
}
