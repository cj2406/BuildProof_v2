package com.buildproof.domain;

public enum SubmissionStatus {
    QUEUED, PROCESSING, ACCEPTED, WRONG_ANSWER, TIME_LIMIT_EXCEEDED, COMPILATION_ERROR, RUNTIME_ERROR, INTERNAL_ERROR;

    public boolean isFinal() {
        return this != QUEUED && this != PROCESSING;
    }
}
