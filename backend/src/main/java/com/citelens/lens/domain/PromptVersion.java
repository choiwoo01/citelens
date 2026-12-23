/*
 * @citelens-id: CL-LNS-DOM-003
 * @citelens-feature: lens
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 프롬프트 버전 식별자 불변 값 객체
 * @citelens-reqs: FR-401, NFR-06
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-DOM-003.md
 * @citelens-depends-on: none
 */
package com.citelens.lens.domain;

public record PromptVersion(String value) {
    public PromptVersion {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("PromptVersion must not be blank");
        }
        value = value.trim();
    }
}
