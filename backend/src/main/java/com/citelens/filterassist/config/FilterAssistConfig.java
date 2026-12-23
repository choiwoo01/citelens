/*
 * @citelens-id: CL-FLT-CFG-001
 * @citelens-feature: filterassist
 * @citelens-layer: config
 * @citelens-pattern: BeanConfig
 * @citelens-role: filterassist 도메인 정책(규칙 폴백, 자동 완화 엔진) 스프링 빈 조립
 * @citelens-reqs: FR-201, FR-203
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-CFG-001.md
 * @citelens-depends-on: CL-FLT-DOM-007, CL-FLT-DOM-008
 */
package com.citelens.filterassist.config;

import com.citelens.filterassist.domain.AutoRelaxationEngine;
import com.citelens.filterassist.domain.RuleBasedPresetFallback;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FilterAssistConfig {
    @Bean
    public RuleBasedPresetFallback ruleBasedPresetFallback() {
        return new RuleBasedPresetFallback();
    }

    @Bean
    public AutoRelaxationEngine autoRelaxationEngine() {
        return new AutoRelaxationEngine();
    }
}
