package com.example.expense.common;

import java.util.Map;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

/** Adds the two properties every error response carries: {@code code} and {@code correlationId}. */
public final class Problems {

    private static final String CODE = "code";
    private static final String CORRELATION_ID = "correlationId";

    private Problems() {
    }

    /** A complete problem for the current request. */
    public static ProblemDetail of(ErrorCode code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(code.status(), detail);
        decorate(problem, code.name(), MDC.get(CorrelationIdFilter.MDC_KEY));
        return problem;
    }

    /** Sets the properties unless the problem already has them. */
    static void decorate(ProblemDetail problem, String code, String correlationId) {
        Map<String, Object> existing = problem.getProperties();
        if (existing == null || !existing.containsKey(CODE)) {
            problem.setProperty(CODE, code);
        }
        if (correlationId != null) {
            problem.setProperty(CORRELATION_ID, correlationId);
        }
    }

    /** Code for errors raised by the framework rather than by an {@link ApiException}. */
    static String codeFor(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> ErrorCode.VALIDATION_FAILED.name();
            case 500 -> ErrorCode.INTERNAL_ERROR.name();
            default -> HttpStatus.valueOf(status.value()).name();
        };
    }
}
