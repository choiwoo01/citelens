/*
 * @citelens-id: CL-SHR-DOM-002
 * @citelens-feature: shared
 * @citelens-layer: domain
 * @citelens-pattern: ErrorCatalog
 * @citelens-role: 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형
 * @citelens-reqs: SHARED
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-DOM-002.md
 * @citelens-depends-on: none
 */
package com.citelens.shared.domain;

public enum ErrorCode {
    INVALID_REQUEST(400, "INVALID_REQUEST", "Invalid request"),
    INVALID_FILTER_AST(400, "INVALID_FILTER_AST", "Invalid filter criteria"),
    FORBIDDEN(403, "FORBIDDEN", "Operation forbidden or disabled"),
    CONFLICT(409, "CONFLICT", "Resource state conflict or lock busy"),
    PAPER_NOT_FOUND(404, "PAPER_NOT_FOUND", "Paper not found"),
    AUTHOR_NOT_FOUND(404, "AUTHOR_NOT_FOUND", "Author not found"),
    JOB_NOT_FOUND(404, "JOB_NOT_FOUND", "Analysis job not found"),
    UNPROCESSABLE_ENTITY(422, "UNPROCESSABLE_ENTITY", "Unprocessable entity"),
    SSRF_BLOCKED(422, "SSRF_BLOCKED", "URL blocked by SSRF policy"),
    EXTERNAL_BUDGET_EXCEEDED(503, "EXTERNAL_BUDGET_EXCEEDED", "External API budget exceeded"),
    EXTERNAL_LLM_ERROR(502, "EXTERNAL_LLM_ERROR", "External LLM request failed"),
    EXTERNAL_SOURCE_ERROR(502, "EXTERNAL_SOURCE_ERROR", "External academic source request failed"),
    INTERNAL_ERROR(500, "INTERNAL_ERROR", "Internal server error");

    private final int httpStatus;
    private final String code;
    private final String defaultTitle;

    ErrorCode(int httpStatus, String code, String defaultTitle) {
        this.httpStatus = httpStatus;
        this.code = code;
        this.defaultTitle = defaultTitle;
    }

    public int httpStatus() {
        return httpStatus;
    }

    public String code() {
        return code;
    }

    public String defaultTitle() {
        return defaultTitle;
    }
}
