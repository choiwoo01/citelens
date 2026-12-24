package com.citelens.support;

import com.citelens.shared.config.CiteLensApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(classes = CiteLensApplication.class)
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    // Singleton containers live for the whole JVM test run (cleaned up by Ryuk) so Spring's
    // cached TestContexts never point at a stopped container port between test classes.
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(
                    DockerImageName.parse("pgvector/pgvector:1.0.0-pg16-trixie").asCompatibleSubstituteFor("postgres"))
                    .withDatabaseName("citelens")
                    .withUsername("citelens")
                    .withPassword("citelens_test")
                    .withSharedMemorySize(256L * 1024 * 1024)
                    .withCommand("postgres", "-c", "random_page_cost=1.1");

    static final GenericContainer<?> REDIS =
            new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
                    .withExposedPorts(6379);

    static {
        POSTGRES.start();
        REDIS.start();
    }

    @DynamicPropertySource
    static void registerRedisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
    }
}
