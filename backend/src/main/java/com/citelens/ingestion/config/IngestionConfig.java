/*
 * @citelens-id: CL-ING-CFG-001
 * @citelens-feature: ingestion
 * @citelens-layer: config
 * @citelens-pattern: BeanConfig
 * @citelens-role: 학술 API RestClient 타임아웃 설정 및 일일 예산 추적기 빈 등록
 * @citelens-reqs: FR-501, NFR-03
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-CFG-001.md
 * @citelens-depends-on: CL-ING-DOM-002, CL-SHR-CFG-003
 */
package com.citelens.ingestion.config;

import com.citelens.ingestion.domain.DailyBudgetTracker;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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
    public DailyBudgetTracker openAlexDailyBudgetTracker(Clock clock, CiteLensRuntimeProperties properties) {
        var oa = properties.academic().openalex();
        return new DailyBudgetTracker(clock, oa.dailyBudgetWarnUsd(), oa.dailyBudgetHardCapUsd());
    }
}
