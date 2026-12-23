/*
 * @citelens-id: CL-SHR-CFG-001
 * @citelens-feature: shared
 * @citelens-layer: config
 * @citelens-pattern: BootstrapConfig
 * @citelens-role: CiteLens Spring Boot 3.3+ 애플리케이션 진입점
 * @citelens-reqs: INFRA
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-CFG-001.md
 * @citelens-depends-on: none
 */
package com.citelens.shared.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication(scanBasePackages = "com.citelens")
@ConfigurationPropertiesScan(basePackages = "com.citelens")
public class CiteLensApplication {
    public static void main(String[] args) {
        SpringApplication.run(CiteLensApplication.class, args);
    }
}
