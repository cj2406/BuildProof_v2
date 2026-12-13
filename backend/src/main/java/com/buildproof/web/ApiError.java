package com.buildproof.web;

import java.time.Instant;
import java.util.List;

/** The one error shape returned by every endpoint (NFR-15). */
public record ApiError(Instant timestamp, int status, String code, String message, String path,
                       List<FieldIssue> fieldErrors) {

    public record FieldIssue(String field, String message) {}

    public static ApiError of(int status, String code, String message, String path, List<FieldIssue> fields) {
        return new ApiError(Instant.now(), status, code, message, path, fields == null ? List.of() : fields);
    }
}
