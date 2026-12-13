package com.buildproof.dto;

import com.buildproof.domain.SubmissionStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class SubmissionDtos {
    private SubmissionDtos() {}

    public record RunRequest(
            @NotBlank String language,
            @NotNull @Size(min = 1, max = 20000) String sourceCode,
            @Size(max = 5000) String stdin) {}

    public record SubmitRequest(
            @NotBlank String language,
            @NotNull @Size(min = 1, max = 20000) String sourceCode) {}

    public record RunResult(SubmissionStatus status, String stdout, String stderr, String compileOutput,
                            String message, Integer timeMs, Integer memoryKb) {}

    /** Hidden cases carry only position/hidden/status/passed/time/memory: no input or output. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record TestResultDto(int position, boolean hidden, SubmissionStatus status, boolean passed,
                                String input, String expectedOutput, String actualOutput, String stderr,
                                Integer timeMs, Integer memoryKb) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record SubmissionDto(
            UUID id, UUID taskId, String taskTitle, UUID trackId, String trackName,
            String language, SubmissionStatus status, String message,
            int passedCount, int totalCount, Integer timeMs, Integer memoryKb, Instant createdAt,
            String sourceCode, List<TestResultDto> results) {}
}
