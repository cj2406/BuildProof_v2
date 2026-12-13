package com.buildproof.web;

import java.util.List;
import org.springframework.http.HttpStatus;

/** Thrown by services; rendered as the single JSON error format by {@link ApiExceptionHandler}. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final List<ApiError.FieldIssue> fieldErrors;
    private final Integer retryAfterSeconds;

    public ApiException(HttpStatus status, String code, String message) {
        this(status, code, message, List.of(), null);
    }

    public ApiException(HttpStatus status, String code, String message, List<ApiError.FieldIssue> fieldErrors,
                        Integer retryAfterSeconds) {
        super(message);
        this.status = status;
        this.code = code;
        this.fieldErrors = fieldErrors;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public static ApiException notFound(String what) {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", what + " not found");
    }

    public static ApiException badRequest(String field, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Validation failed",
                List.of(new ApiError.FieldIssue(field, message)), null);
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
    public List<ApiError.FieldIssue> getFieldErrors() { return fieldErrors; }
    public Integer getRetryAfterSeconds() { return retryAfterSeconds; }
}
