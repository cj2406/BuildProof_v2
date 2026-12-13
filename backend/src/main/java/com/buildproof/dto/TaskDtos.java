package com.buildproof.dto;

import com.buildproof.domain.TaskStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class TaskDtos {
    private TaskDtos() {}

    public record TestCaseRequest(
            @NotNull @Size(max = 5000) String input,
            @NotNull @Size(max = 5000) String expectedOutput,
            boolean hidden) {}

    public record TaskRequest(
            @NotBlank @Size(max = 150) String title,
            @NotBlank @Size(max = 20000) String instructions,
            /** language id (java, javascript, python) to starter code. Missing languages get a default template. */
            Map<@NotBlank String, @Size(max = 20000) String> starterCode,
            @NotEmpty @Size(max = 30) List<@Valid TestCaseRequest> testCases) {}

    public record SampleTest(String input, String expectedOutput) {}

    /** What a learner sees: visible cases in full, hidden cases only counted. */
    public record TaskView(
            UUID id, UUID trackId, String trackName, String title, String instructions, int position,
            List<String> languages, Map<String, String> starterCode,
            List<SampleTest> sampleTests, int hiddenTestCount,
            TaskStatus status, UUID previousTaskId, UUID nextTaskId) {}

    public record AuthorTestCase(String input, String expectedOutput, boolean hidden) {}

    public record AuthorTaskView(
            UUID id, UUID trackId, String trackName, String title, String instructions, int position,
            Map<String, String> starterCode, List<AuthorTestCase> testCases) {}
}
