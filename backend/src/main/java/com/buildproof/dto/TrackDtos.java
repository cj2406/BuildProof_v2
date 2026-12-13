package com.buildproof.dto;

import com.buildproof.domain.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public final class TrackDtos {
    private TrackDtos() {}

    public record TrackRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 1000) String description) {}

    /** solvedCount is null for visitors (not signed in). */
    public record TrackSummary(UUID id, String name, String description, int taskCount, Integer solvedCount) {}

    /** status is null for visitors. */
    public record TaskSummary(UUID id, String title, int position, TaskStatus status) {}

    public record TrackDetail(UUID id, String name, String description, int taskCount, Integer solvedCount,
                              List<TaskSummary> tasks) {}

    public record ReorderRequest(@NotEmpty List<UUID> taskIds) {}
}
