/*
 * @citelens-id: CL-TRE-CFG-001
 * @citelens-feature: dependencytree
 * @citelens-layer: config
 * @citelens-pattern: BeanConfig
 * @citelens-role: DependencyTreePruner 도메인 정책 빈 조립
 * @citelens-reqs: FR-301, FR-302
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-CFG-001.md
 * @citelens-depends-on: CL-TRE-DOM-005, CL-TRE-DOM-010
 */
package com.citelens.dependencytree.config;

import com.citelens.dependencytree.domain.DependencyTreePruner;
import com.citelens.dependencytree.domain.MainPathAnalyzer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DependencyTreeConfig {

    @Bean
    public DependencyTreePruner dependencyTreePruner() {
        return new DependencyTreePruner();
    }

    @Bean
    public MainPathAnalyzer mainPathAnalyzer() {
        return new MainPathAnalyzer();
    }
}
