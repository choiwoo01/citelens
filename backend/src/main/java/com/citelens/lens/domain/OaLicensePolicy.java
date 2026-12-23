/*
 * @citelens-id: CL-LNS-DOM-007
 * @citelens-feature: lens
 * @citelens-layer: domain
 * @citelens-pattern: DomainPolicy
 * @citelens-role: Open Access 라이선스 화이트리스트 기반 본문 임시 파싱 허용 정책
 * @citelens-reqs: FR-402, NFR-07
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-DOM-007.md
 * @citelens-depends-on: none
 */
package com.citelens.lens.domain;

import java.util.List;
import java.util.Locale;

public class OaLicensePolicy {
    private static final List<String> ALLOWED_PREFIXES = List.of(
            "cc-by", "cc0", "public-domain", "arxiv", "pmc-open", "mit", "apache-2.0"
    );

    public boolean isFullTextAllowed(boolean isOpenAccess, String oaLicense) {
        if (!isOpenAccess || oaLicense == null || oaLicense.isBlank()) {
            return false;
        }
        String normalized = oaLicense.trim().toLowerCase(Locale.ROOT).replace(' ', '-');
        for (String prefix : ALLOWED_PREFIXES) {
            if (normalized.equals(prefix) || normalized.startsWith(prefix + "-")) {
                return true;
            }
        }
        return false;
    }
}
