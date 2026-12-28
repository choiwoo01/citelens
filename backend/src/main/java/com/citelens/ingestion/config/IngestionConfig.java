/*
 * @citelens-id: CL-ING-CFG-001
 * @citelens-feature: ingestion
 * @citelens-layer: config
 * @citelens-pattern: BeanConfig
 * @citelens-role: 학술 API RestClient, 공유 S2 CircuitBreaker/Bulkhead, 일일 예산 추적기 및 seed-60-papers.json 빈 등록
 * @citelens-reqs: FR-102, FR-303, FR-501, NFR-03, NFR-05
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-CFG-001.md
 * @citelens-depends-on: CL-ING-DOM-002, CL-ING-DOM-003, CL-ING-DOM-004, CL-SHR-CFG-003, CL-SHR-DOM-004
 */
package com.citelens.ingestion.config;

import com.citelens.ingestion.domain.CitationStanceClassifier;
import com.citelens.ingestion.domain.DailyBudgetTracker;
import com.citelens.ingestion.domain.SeedCatalog;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.SsrfUrlPolicy;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class IngestionConfig {

    @Bean
    public RestClient academicRestClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(15_000);
        return RestClient.builder().requestFactory(factory).build();
    }

    @Bean
    public CircuitBreaker semanticScholarCircuitBreaker() {
        return CircuitBreaker.of("semanticScholar", CircuitBreakerConfig.custom()
                .slidingWindowSize(10)
                .failureRateThreshold(50.0f)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .build());
    }

    @Bean
    public Bulkhead semanticScholarBulkhead() {
        return Bulkhead.of("semanticScholar", BulkheadConfig.custom()
                .maxConcurrentCalls(1)
                .maxWaitDuration(Duration.ofSeconds(3))
                .build());
    }

    @Bean
    public DailyBudgetTracker openAlexDailyBudgetTracker(Clock clock, CiteLensRuntimeProperties properties) {
        var oa = properties.academic().openalex();
        return new DailyBudgetTracker(clock, oa.dailyBudgetWarnUsd(), oa.dailyBudgetHardCapUsd());
    }

    @Bean
    public CitationStanceClassifier citationStanceClassifier() {
        return new CitationStanceClassifier();
    }

    @Bean
    public SsrfUrlPolicy.DnsResolver externalDnsResolver() {
        return InetAddress::getAllByName;
    }

    @Bean
    public SeedCatalog seedCatalog(ObjectMapper objectMapper) throws IOException {
        ClassPathResource resource = new ClassPathResource("data/seed-60-papers.json");
        Map<String, List<String>> byDomain = new LinkedHashMap<>();
        try (InputStream is = resource.getInputStream()) {
            JsonNode domains = objectMapper.readTree(is).path("domains");
            Iterator<Map.Entry<String, JsonNode>> fields = domains.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> entry = fields.next();
                List<String> ids = new ArrayList<>();
                for (JsonNode paper : entry.getValue()) {
                    String arxivId = paper.path("arxivId").asText("").trim();
                    if (!arxivId.isEmpty()) {
                        ids.add(arxivId);
                    }
                }
                byDomain.put(entry.getKey(), ids);
            }
        }
        return new SeedCatalog(byDomain);
    }
}
