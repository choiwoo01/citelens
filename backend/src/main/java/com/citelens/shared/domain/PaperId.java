/*
 * @citelens-id: CL-SHR-DOM-001
 * @citelens-feature: shared
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 정규화 논문 식별자(양수 long) 불변 값 객체
 * @citelens-reqs: SHARED
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-DOM-001.md
 * @citelens-depends-on: none
 */
package com.citelens.shared.domain;

public record PaperId(long value) {
    public PaperId {
        if (value <= 0L) {
            throw new IllegalArgumentException("PaperId must be positive, got: " + value);
        }
    }
}
