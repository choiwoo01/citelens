/*
 * @citelens-id: CL-LNS-CFG-001
 * @citelens-feature: lens
 * @citelens-layer: config
 * @citelens-pattern: BeanConfig
 * @citelens-role: OA 라이선스 정책 및 원문 근거 검증기 도메인 스프링 빈 조립
 * @citelens-reqs: FR-402, NFR-04, NFR-07
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-CFG-001.md
 * @citelens-depends-on: CL-LNS-DOM-007, CL-LNS-DOM-008
 */
package com.citelens.lens.config;

import com.citelens.lens.domain.EvidenceVerifier;
import com.citelens.lens.domain.OaLicensePolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LensDomainConfig {
    @Bean
    public OaLicensePolicy oaLicensePolicy() {
        return new OaLicensePolicy();
    }

    @Bean
    public EvidenceVerifier evidenceVerifier() {
        return new EvidenceVerifier();
    }
}
