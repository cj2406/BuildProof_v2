package com.buildproof.service;

import com.buildproof.dto.ProgressDtos.ProgressResponse;
import com.buildproof.dto.ProgressDtos.TrackProgress;
import com.buildproof.dto.UserDtos.UserDto;
import com.buildproof.repo.TrackRepository;
import com.buildproof.repo.UserRepository;
import com.buildproof.web.ApiException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MeService {

    private final UserRepository users;
    private final TrackRepository tracks;
    private final ProgressService progress;
    private final SubmissionService submissions;

    public MeService(UserRepository users, TrackRepository tracks, ProgressService progress,
                     SubmissionService submissions) {
        this.users = users;
        this.tracks = tracks;
        this.progress = progress;
        this.submissions = submissions;
    }

    @Transactional(readOnly = true)
    public UserDto me(UUID userId) {
        return users.findById(userId).map(UserDto::of).orElseThrow(() -> ApiException.notFound("User"));
    }

    @Transactional(readOnly = true)
    public ProgressResponse progress(UUID userId) {
        Map<UUID, Integer> totals = progress.taskCountByTrack();
        Map<UUID, Integer> solved = progress.solvedCountByTrack(userId);
        List<TrackProgress> rows = tracks.findAllByOrderByCreatedAtAsc().stream()
                .map(t -> new TrackProgress(t.getId(), t.getName(),
                        totals.getOrDefault(t.getId(), 0), solved.getOrDefault(t.getId(), 0)))
                .toList();
        return new ProgressResponse(rows, submissions.recent(userId, 10));
    }
}
