/*
 * @citelens-id: CL-SHR-DOM-003
 * @citelens-feature: shared
 * @citelens-layer: domain
 * @citelens-pattern: DomainException
 * @citelens-role: ErrorCode를 보유하는 도메인 공통 런타임 예외
 * @citelens-reqs: SHARED
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-DOM-003.md
 * @citelens-depends-on: CL-SHR-DOM-002
 */
package com.citelens.shared.domain;

import java.util.Objects;

public class DomainException extends RuntimeException {
    private final ErrorCode errorCode;

    public DomainException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
    }

    public DomainException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
    }

    public ErrorCode errorCode() {
        return errorCode;
    }
}
