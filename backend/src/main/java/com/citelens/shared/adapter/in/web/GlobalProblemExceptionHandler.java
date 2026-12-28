/*
 * @citelens-id: CL-SHR-AIN-001
 * @citelens-feature: shared
 * @citelens-layer: adapter-in
 * @citelens-pattern: ProblemDetailAdvice
 * @citelens-role: RFC 7807 ProblemDetail 전역 예외 응답 변환기(Spring MVC 4xx 보존)
 * @citelens-reqs: INFRA, NFR-05
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-AIN-001.md
 * @citelens-depends-on: CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.shared.adapter.in.web;

import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import java.net.URI;
import org.springframework.beans.TypeMismatchException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalProblemExceptionHandler extends ResponseEntityExceptionHandler {
    private static final String PROBLEM_BASE_URI = "https://citelens.dev/errors/";
    private final ObjectProvider<Tracer> tracerProvider;

    public GlobalProblemExceptionHandler(ObjectProvider<Tracer> tracerProvider) {
        this.tracerProvider = tracerProvider;
    }

    @ExceptionHandler(DomainException.class)
    public ProblemDetail handleDomainException(DomainException ex) {
        return buildProblem(ex.errorCode(), ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArgument(IllegalArgumentException ex) {
        return buildProblem(ErrorCode.INVALID_FILTER_AST, ex.getMessage());
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request
    ) {
        String name = ex.getPropertyName() != null ? ex.getPropertyName() : "parameter";
        return ResponseEntity.status(status)
                .headers(headers)
                .body(buildProblem(ErrorCode.INVALID_REQUEST, "Invalid parameter: " + name));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request
    ) {
        return ResponseEntity.status(status)
                .headers(headers)
                .body(buildProblem(ErrorCode.INVALID_REQUEST, "Malformed or unreadable JSON request body"));
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        return buildProblem(ErrorCode.INTERNAL_ERROR, "Unexpected server error");
    }

    private ProblemDetail buildProblem(ErrorCode errorCode, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatusCode.valueOf(errorCode.httpStatus()),
                detail != null ? detail : errorCode.defaultTitle()
        );
        problem.setType(URI.create(PROBLEM_BASE_URI + errorCode.code().toLowerCase()));
        problem.setTitle(errorCode.defaultTitle());
        problem.setProperty("errorCode", errorCode.code());
        problem.setProperty("traceId", resolveTraceId());
        return problem;
    }

    private String resolveTraceId() {
        Tracer tracer = tracerProvider.getIfAvailable();
        if (tracer == null) {
            return "none";
        }
        Span span = tracer.currentSpan();
        return span != null ? span.context().traceId() : "none";
    }
}
