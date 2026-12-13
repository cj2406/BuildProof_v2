package com.buildproof.web;

import com.buildproof.config.CurrentUser;
import com.buildproof.dto.SubmissionDtos.RunRequest;
import com.buildproof.dto.SubmissionDtos.RunResult;
import com.buildproof.dto.SubmissionDtos.SubmissionDto;
import com.buildproof.dto.SubmissionDtos.SubmitRequest;
import com.buildproof.dto.TaskDtos.AuthorTaskView;
import com.buildproof.dto.TaskDtos.TaskRequest;
import com.buildproof.dto.TaskDtos.TaskView;
import com.buildproof.service.SubmissionService;
import com.buildproof.service.TaskService;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {

    private static final String AUTHOR = "hasAnyRole('AUTHOR','ADMIN')";

    private final TaskService tasks;
    private final SubmissionService submissions;

    public TaskController(TaskService tasks, SubmissionService submissions) {
        this.tasks = tasks;
        this.submissions = submissions;
    }

    @GetMapping("/{id}")
    public TaskView get(@PathVariable UUID id, Authentication auth) {
        return tasks.view(id, CurrentUser.id(auth));
    }

    @GetMapping("/{id}/author")
    @PreAuthorize(AUTHOR)
    public AuthorTaskView getForAuthor(@PathVariable UUID id) {
        return tasks.authorView(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize(AUTHOR)
    public AuthorTaskView update(@PathVariable UUID id, @Valid @RequestBody TaskRequest req) {
        return tasks.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(AUTHOR)
    public void delete(@PathVariable UUID id) {
        tasks.delete(id);
    }

    @PostMapping("/{id}/run")
    public RunResult run(@PathVariable UUID id, @Valid @RequestBody RunRequest req, Authentication auth) {
        return submissions.run(CurrentUser.id(auth), id, req);
    }

    @PostMapping("/{id}/submissions")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public SubmissionDto submit(@PathVariable UUID id, @Valid @RequestBody SubmitRequest req, Authentication auth) {
        return submissions.submit(CurrentUser.id(auth), id, req);
    }

    @GetMapping("/{id}/submissions")
    public List<SubmissionDto> history(@PathVariable UUID id, Authentication auth) {
        return submissions.historyForTask(CurrentUser.id(auth), id);
    }
}
