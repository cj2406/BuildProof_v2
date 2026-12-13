package com.buildproof.dto;

import java.util.List;
import java.util.UUID;

public final class ProgressDtos {
    private ProgressDtos() {}

    public record TrackProgress(UUID trackId, String trackName, int totalTasks, int solvedTasks) {}

    public record ProgressResponse(List<TrackProgress> tracks, List<SubmissionDtos.SubmissionDto> recentSubmissions) {}

    public record TaskStat(UUID taskId, String taskTitle, UUID trackId, String trackName, long submissions,
                           long accepted, long learnersAttempted, long learnersSolved) {}

    public record StatsResponse(long totalSubmissions, long totalAccepted, List<TaskStat> tasks) {}
}
