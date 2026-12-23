/*
 * @citelens-id: CL-FLT-DOM-004
 * @citelens-feature: filterassist
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 과소 결과 자동 완화 이력 단일 단계 이벤트 불변 record
 * @citelens-reqs: FR-203
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-DOM-004.md
 * @citelens-depends-on: none
 */
package com.citelens.filterassist.domain;

public record RelaxationEvent(
        int step,
        String field,
        String before,
        String after,
        String reason
) {
    public RelaxationEvent {
        if (step < 1 || step > 3) {
            throw new IllegalArgumentException("Relaxation step must be between 1 and 3");
        }
        if (field == null || field.isBlank()) {
            throw new IllegalArgumentException("field must not be blank");
        }
        if (before == null || before.isBlank()) {
            throw new IllegalArgumentException("before must not be blank");
        }
        if (after == null || after.isBlank()) {
            throw new IllegalArgumentException("after must not be blank");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("reason must not be blank");
        }
    }
}
