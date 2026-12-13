package com.buildproof.service;

import com.buildproof.domain.Task;
import com.buildproof.domain.Track;
import com.buildproof.dto.TrackDtos.ReorderRequest;
import com.buildproof.dto.TrackDtos.TaskSummary;
import com.buildproof.dto.TrackDtos.TrackDetail;
import com.buildproof.dto.TrackDtos.TrackRequest;
import com.buildproof.dto.TrackDtos.TrackSummary;
import com.buildproof.domain.TaskStatus;
import com.buildproof.repo.TaskRepository;
import com.buildproof.repo.TrackRepository;
import com.buildproof.web.ApiException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TrackService {

    private final TrackRepository tracks;
    private final TaskRepository tasks;
    private final ProgressService progress;

    public TrackService(TrackRepository tracks, TaskRepository tasks, ProgressService progress) {
        this.tracks = tracks;
        this.tasks = tasks;
        this.progress = progress;
    }

    /** userId may be null (visitor): then no progress is included. */
    @Transactional(readOnly = true)
    public List<TrackSummary> list(UUID userId, String query) {
        String q = query == null ? "" : query.trim();
        List<Track> found = q.isEmpty()
                ? tracks.findAllByOrderByCreatedAtAsc()
                : tracks.findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCaseOrderByCreatedAtAsc(q, q);
        Map<UUID, Integer> totals = progress.taskCountByTrack();
        Map<UUID, Integer> solved = userId == null ? Map.of() : progress.solvedCountByTrack(userId);
        return found.stream().map(t -> new TrackSummary(t.getId(), t.getName(), t.getDescription(),
                totals.getOrDefault(t.getId(), 0),
                userId == null ? null : solved.getOrDefault(t.getId(), 0))).toList();
    }

    @Transactional(readOnly = true)
    public TrackDetail detail(UUID id, UUID userId) {
        Track track = tracks.findById(id).orElseThrow(() -> ApiException.notFound("Track"));
        List<Task> trackTasks = tasks.findByTrackIdOrderByPositionAsc(id);
        Map<UUID, TaskStatus> statuses = userId == null ? Map.of() : progress.taskStatuses(userId, id, trackTasks);
        List<TaskSummary> summaries = trackTasks.stream()
                .map(t -> new TaskSummary(t.getId(), t.getTitle(), t.getPosition(),
                        userId == null ? null : statuses.get(t.getId()))).toList();
        Integer solved = userId == null ? null
                : (int) summaries.stream().filter(s -> s.status() == TaskStatus.SOLVED).count();
        return new TrackDetail(track.getId(), track.getName(), track.getDescription(), summaries.size(), solved,
                summaries);
    }

    @Transactional
    public TrackDetail create(TrackRequest req) {
        Track t = tracks.save(new Track(req.name().trim(), req.description().trim()));
        return detail(t.getId(), null);
    }

    @Transactional
    public TrackDetail update(UUID id, TrackRequest req) {
        Track t = tracks.findById(id).orElseThrow(() -> ApiException.notFound("Track"));
        t.setName(req.name().trim());
        t.setDescription(req.description().trim());
        return detail(id, null);
    }

    @Transactional
    public void delete(UUID id) {
        Track t = tracks.findById(id).orElseThrow(() -> ApiException.notFound("Track"));
        tracks.delete(t);
    }

    @Transactional
    public TrackDetail reorder(UUID trackId, ReorderRequest req) {
        if (!tracks.existsById(trackId)) throw ApiException.notFound("Track");
        List<Task> current = tasks.findByTrackIdOrderByPositionAsc(trackId);
        Set<UUID> have = new HashSet<>();
        current.forEach(t -> have.add(t.getId()));
        Set<UUID> given = new HashSet<>(req.taskIds());
        if (given.size() != req.taskIds().size() || !given.equals(have)) {
            throw ApiException.badRequest("taskIds", "Must list every Task of this Track exactly once");
        }
        Map<UUID, Task> byId = new java.util.HashMap<>();
        current.forEach(t -> byId.put(t.getId(), t));
        int position = 1;
        for (UUID id : req.taskIds()) {
            byId.get(id).setPosition(position++);
        }
        return detail(trackId, null);
    }
}
