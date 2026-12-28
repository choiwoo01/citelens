package com.citelens.lens;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.citelens.lens.adapter.out.cache.RedisGeminiBudgetGuardAdapter;
import com.citelens.lens.adapter.out.cache.RedisLensSingleFlightLockAdapter;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.support.AbstractIntegrationTest;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;

class LensDistributedGuardsIntegrationTest extends AbstractIntegrationTest {
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-28T00:00:00Z"), ZoneOffset.UTC);

    private final StringRedisTemplate redisTemplate;

    @Autowired
    LensDistributedGuardsIntegrationTest(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @BeforeEach
    void resetRedis() {
        Set<String> keys = redisTemplate.keys("citelens:test:*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
        redisTemplate.delete("citelens:budget:gemini:202612");
    }

    @Test
    void singleFlightLockRefusesReleaseWhenOwnedByAnotherToken() {
        RedisLensSingleFlightLockAdapter lock = new RedisLensSingleFlightLockAdapter(redisTemplate);
        String key = "citelens:test:lock:single-flight";

        Optional<String> tokenA = lock.tryAcquire(key, Duration.ofSeconds(30));
        assertThat(tokenA).isPresent();
        assertThat(lock.tryAcquire(key, Duration.ofSeconds(30))).isEmpty();

        // Simulate TTL expiry + worker B acquiring the lock
        redisTemplate.opsForValue().set(key, "owner-B-token", Duration.ofSeconds(30));

        // Worker A releasing with stale token MUST NOT delete worker B's lock
        lock.release(key, tokenA.get());
        assertThat(redisTemplate.opsForValue().get(key)).isEqualTo("owner-B-token");

        // Owner B releasing with its own token deletes cleanly
        lock.release(key, "owner-B-token");
        assertThat(redisTemplate.opsForValue().get(key)).isNull();
    }

    @Test
    void geminiMonthlyBudgetGuardBlocksAtomicallyAtHardCapWithoutOverIncrementing() {
        CiteLensRuntimeProperties props = new CiteLensRuntimeProperties(
                new CiteLensRuntimeProperties.Llm("gemini", new CiteLensRuntimeProperties.Gemini(
                        "https://generativelanguage.googleapis.com/v1beta", "", "m", "m",
                        "low", "low", false, new BigDecimal("0.01"), new BigDecimal("0.01"),
                        "gemini-embedding-2", 768)),
                null, null, null, null, null, null
        );
        RedisGeminiBudgetGuardAdapter guardA = new RedisGeminiBudgetGuardAdapter(redisTemplate, FIXED_CLOCK, props);
        RedisGeminiBudgetGuardAdapter guardB = new RedisGeminiBudgetGuardAdapter(redisTemplate, FIXED_CLOCK, props);

        guardA.reserveMicroUsd(6_000L);
        assertThatThrownBy(() -> guardB.reserveMicroUsd(5_000L))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode()).isEqualTo(ErrorCode.EXTERNAL_BUDGET_EXCEEDED));
        assertThat(redisTemplate.opsForValue().get("citelens:budget:gemini:202612")).isEqualTo("6000");

        // Exact cap still succeeds
        guardB.reserveMicroUsd(4_000L);
        assertThat(redisTemplate.opsForValue().get("citelens:budget:gemini:202612")).isEqualTo("10000");
    }
}
