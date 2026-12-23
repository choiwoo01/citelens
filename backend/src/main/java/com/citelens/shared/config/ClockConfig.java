/*
 * @citelens-id: CL-SHR-CFG-002
 * @citelens-feature: shared
 * @citelens-layer: config
 * @citelens-pattern: BeanConfig
 * @citelens-role: 결정론적 테스트를 위한 UTC Clock 빈 등록
 * @citelens-reqs: INFRA
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-CFG-002.md
 * @citelens-depends-on: none
 */
package com.citelens.shared.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {
    @Bean
    public Clock systemClock() {
        return Clock.systemUTC();
    }
}
