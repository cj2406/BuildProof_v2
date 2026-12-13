package com.buildproof.service;

import com.buildproof.domain.SubmissionStatus;
import com.buildproof.domain.Task;
import com.buildproof.domain.TaskStatus;
import com.buildproof.repo.SubmissionRepository;
import com.buildproof.repo.TaskRepository;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Task status is derived from submissions: Solved if any was accepted, Attempted if any was graded. */
@Service
public class ProgressService {

    private final SubmissionRepository submissions;
    private final TaskRepository tasks;

    public ProgressService(SubmissionRepository submissions, TaskRepository tasks) {
        this.submissions = submissions;
        this.tasks = tasks;
    }

    public Map<UUID, TaskStatus> taskStatuses(UUID userId, UUID trackId, List<Task> trackTasks) {
        Set<UUID> solved = new HashSet<>(submissions.findTaskIdsWithStatus(userId, trackId,
                SubmissionStatus.ACCEPTED));
        Set<UUID> attempted = new HashSet<>(submissions.findAttemptedTaskIds(userId, trackId,
                SubmissionStatus.INTERNAL_ERROR));
        Map<UUID, TaskStatus> out = new HashMap<>();
        for (Task t : trackTasks) {
            out.put(t.getId(), solved.contains(t.getId()) ? TaskStatus.SOLVED
                    : attempted.contains(t.getId()) ? TaskStatus.ATTEMPTED : TaskStatus.NOT_STARTED);
        }
        return out;
    }

    public Map<UUID, Integer> solvedCountByTrack(UUID userId) {
        Map<UUID, Integer> out = new HashMap<>();
        for (SubmissionRepository.TrackSolved row : submissions.countSolvedByTrack(userId,
                SubmissionStatus.ACCEPTED)) {
            out.put(row.getTrackId(), (int) row.getSolved());
        }
        return out;
    }

    public Map<UUID, Integer> taskCountByTrack() {
        Map<UUID, Integer> out = new HashMap<>();
        for (TaskRepository.TrackCount row : tasks.countTasksByTrack()) {
            out.put(row.getTrackId(), (int) row.getTotal());
        }
        return out;
    }
}
