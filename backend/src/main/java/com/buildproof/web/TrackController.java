package com.buildproof.web;

import com.buildproof.config.CurrentUser;
import com.buildproof.dto.TaskDtos.AuthorTaskView;
import com.buildproof.dto.TaskDtos.TaskRequest;
import com.buildproof.dto.TrackDtos.ReorderRequest;
import com.buildproof.dto.TrackDtos.TrackDetail;
import com.buildproof.dto.TrackDtos.TrackRequest;
import com.buildproof.dto.TrackDtos.TrackSummary;
import com.buildproof.service.TaskService;
import com.buildproof.service.TrackService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tracks")
public class TrackController {

    private static final String AUTHOR = "hasAnyRole('AUTHOR','ADMIN')";

    private final TrackService tracks;
    private final TaskService tasks;

    public TrackController(TrackService tracks, TaskService tasks) {
        this.tracks = tracks;
        this.tasks = tasks;
    }

    /** Public. Progress fields are filled in only when a valid token is sent. */
    @GetMapping
    public List<TrackSummary> list(@RequestParam(required = false) String q, Authentication auth) {
        return tracks.list(CurrentUser.idOrNull(auth), q);
    }

    @GetMapping("/{id}")
    public TrackDetail get(@PathVariable UUID id, Authentication auth) {
        return tracks.detail(id, CurrentUser.idOrNull(auth));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(AUTHOR)
    public TrackDetail create(@Valid @RequestBody TrackRequest req) {
        return tracks.create(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize(AUTHOR)
    public TrackDetail update(@PathVariable UUID id, @Valid @RequestBody TrackRequest req) {
        return tracks.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(AUTHOR)
    public void delete(@PathVariable UUID id) {
        tracks.delete(id);
    }

    @PostMapping("/{id}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(AUTHOR)
    public AuthorTaskView createTask(@PathVariable UUID id, @Valid @RequestBody TaskRequest req) {
        return tasks.create(id, req);
    }

    @PutMapping("/{id}/tasks/order")
    @PreAuthorize(AUTHOR)
    public TrackDetail reorder(@PathVariable UUID id, @Valid @RequestBody ReorderRequest req) {
        return tracks.reorder(id, req);
    }
}
