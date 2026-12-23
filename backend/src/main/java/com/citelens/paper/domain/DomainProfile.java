/*
 * @citelens-id: CL-PPR-DOM-012
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: ValueEnum
 * @citelens-role: 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑
 * @citelens-reqs: FR-101, FR-102
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-012.md
 * @citelens-depends-on: none
 */
package com.citelens.paper.domain;

import java.util.Locale;

public enum DomainProfile {
    CS_AI,
    BIOMED_HEALTH,
    GENERAL;

    public static DomainProfile fromOpenAlexDomainField(String domain, String field) {
        String normField = field == null ? "" : field.toLowerCase(Locale.ROOT);
        String normDomain = domain == null ? "" : domain.toLowerCase(Locale.ROOT);
        if (normField.contains("computer science") || normField.contains("artificial intelligence")
                || normField.contains("engineering") || normField.contains("mathematics")) {
            return CS_AI;
        }
        if (normDomain.contains("health sciences") || normDomain.contains("life sciences")
                || normField.contains("medicine") || normField.contains("biochemistry")
                || normField.contains("neuroscience") || normField.contains("pharmacology")) {
            return BIOMED_HEALTH;
        }
        return GENERAL;
    }
}
