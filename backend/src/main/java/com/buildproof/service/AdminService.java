package com.buildproof.service;

import com.buildproof.domain.AppUser;
import com.buildproof.domain.Role;
import com.buildproof.domain.SubmissionStatus;
import com.buildproof.domain.Task;
import com.buildproof.dto.ProgressDtos.StatsResponse;
import com.buildproof.dto.ProgressDtos.TaskStat;
import com.buildproof.dto.UserDtos.UserDto;
import com.buildproof.repo.SubmissionRepository;
import com.buildproof.repo.TaskRepository;
import com.buildproof.repo.UserRepository;
import com.buildproof.web.ApiException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

    private final UserRepository users;
    private final TaskRepository tasks;
    private final SubmissionRepository submissions;

    public AdminService(UserRepository users, TaskRepository tasks, SubmissionRepository submissions) {
        this.users = users;
        this.tasks = tasks;
        this.submissions = submissions;
    }

    @Transactional(readOnly = true)
    public List<UserDto> listUsers() {
        return users.findAllByOrderByEmailAsc().stream().map(UserDto::of).toList();
    }

    /** Admins grant Author/Admin to others. They cannot change their own role (no accidental lock-out). */
    @Transactional
    public UserDto setRole(UUID actingAdminId, UUID targetId, Role role) {
        if (actingAdminId.equals(targetId)) {
            throw new ApiException(HttpStatus.CONFLICT, "CANNOT_CHANGE_OWN_ROLE",
                    "You cannot change your own role");
        }
        AppUser target = users.findById(targetId).orElseThrow(() -> ApiException.notFound("User"));
        target.setRole(role);
        return UserDto.of(target);
    }

    @Transactional(readOnly = true)
    public StatsResponse stats() {
        List<SubmissionStatus> pending = SubmissionStore.PENDING;
        Map<UUID, SubmissionRepository.TaskStats> stats = new HashMap<>();
        submissions.statsByTask(SubmissionStatus.ACCEPTED, pending).forEach(r -> stats.put(r.getTaskId(), r));
        Map<UUID, Long> attempted = new HashMap<>();
        submissions.learnersAttemptedByTask(pending).forEach(r -> attempted.put(r.getTaskId(), r.getLearners()));
        Map<UUID, Long> solved = new HashMap<>();
        submissions.learnersSolvedByTask(SubmissionStatus.ACCEPTED)
                .forEach(r -> solved.put(r.getTaskId(), r.getLearners()));

        long totalSubs = 0;
        long totalOk = 0;
        List<TaskStat> rows = new java.util.ArrayList<>();
        for (Task t : tasks.findAllWithTrackOrdered()) {
            SubmissionRepository.TaskStats s = stats.get(t.getId());
            long n = s == null ? 0 : s.getTotal();
            long ok = s == null ? 0 : s.getAccepted();
            totalSubs += n;
            totalOk += ok;
            rows.add(new TaskStat(t.getId(), t.getTitle(), t.getTrack().getId(), t.getTrack().getName(), n, ok,
                    attempted.getOrDefault(t.getId(), 0L), solved.getOrDefault(t.getId(), 0L)));
        }
        return new StatsResponse(totalSubs, totalOk, rows);
    }
}
