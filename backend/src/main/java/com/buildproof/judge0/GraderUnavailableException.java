package com.buildproof.judge0;

/** Judge0 could not be reached or gave an unusable answer. Callers keep the user's code and offer retry. */
public class GraderUnavailableException extends RuntimeException {
    public GraderUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
