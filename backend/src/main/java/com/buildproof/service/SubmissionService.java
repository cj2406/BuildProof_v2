package com.buildproof.service;

import com.buildproof.domain.AppUser;
import com.buildproof.domain.Language;
import com.buildproof.domain.Submission;
import com.buildproof.domain.Task;
import com.buildproof.dto.SubmissionDtos.RunRequest;
import com.buildproof.dto.SubmissionDtos.RunResult;
import com.buildproof.dto.SubmissionDtos.SubmissionDto;
import com.buildproof.dto.SubmissionDtos.SubmitRequest;
import com.buildproof.judge0.GraderUnavailableException;
import com.buildproof.judge0.Judge0Executor;
import com.buildproof.judge0.Judge0Result;
import com.buildproof.repo.SubmissionRepository;
import com.buildproof.repo.TaskRepository;
import com.buildproof.repo.UserRepository;
import com.buildproof.web.ApiException;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubmissionService {

    private final SubmissionRepository submissions;
    private final TaskRepository tasks;
    private final UserRepository users;
    private final Judge0Executor judge0;
    private final RateLimiter rateLimiter;
    private final ApplicationEventPublisher events;
    private final TaskService taskService;

    public SubmissionService(SubmissionRepository submissions, TaskRepository tasks, UserRepository users,
                             Judge0Executor judge0, RateLimiter rateLimiter, ApplicationEventPublisher events,
                             TaskService taskService) {
        this.submissions = submissions;
        this.tasks = tasks;
        this.users = users;
        this.judge0 = judge0;
        this.rateLimiter = rateLimiter;
        this.events = events;
        this.taskService = taskService;
    }

    /** Run against the learner's own sample input. Not stored and not graded. No DB transaction is held. */
    public RunResult run(UUID userId, UUID taskId, RunRequest req) {
        rateLimiter.check(userId);
        Language language = taskService.parseLanguage(req.language());
        if (!tasks.existsById(taskId)) throw ApiException.notFound("Task");
        Judge0Result r;
        try {
            r = judge0.execute(language, req.sourceCode(), req.stdin());
        } catch (GraderUnavailableException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "GRADER_UNAVAILABLE",
                    GradingService.GRADER_DOWN_MESSAGE);
        }
        return new RunResult(GradingService.mapStatus(r.statusId()), r.stdout(), r.stderr(), r.compileOutput(),
                r.message(), r.timeMs(), r.memoryKb());
    }

    /** Creates a QUEUED submission and returns at once; grading continues in the background. */
    @Transactional
    public SubmissionDto submit(UUID userId, UUID taskId, SubmitRequest req) {
        rateLimiter.check(userId);
        Language language = taskService.parseLanguage(req.language());
        Task task = tasks.findById(taskId).orElseThrow(() -> ApiException.notFound("Task"));
        int tests = task.getTestCases().size();
        if (tests == 0) {
            throw new ApiException(HttpStatus.CONFLICT, "TASK_HAS_NO_TESTS", "This Task has no test cases yet");
        }
        AppUser user = users.getReferenceById(userId);
        Submission s = submissions.save(new Submission(user, task, language, req.sourceCode(), tests));
        events.publishEvent(new GradingTrigger.SubmissionCreated(s.getId()));
        return SubmissionMapper.toDto(s, false);
    }

    @Transactional(readOnly = true)
    public SubmissionDto get(UUID userId, UUID submissionId) {
        Submission s = submissions.findDetailedById(submissionId)
                .filter(x -> x.getUser().getId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("Submission"));
        return SubmissionMapper.toDto(s, true);
    }

    @Transactional(readOnly = true)
    public List<SubmissionDto> historyForTask(UUID userId, UUID taskId) {
        return submissions.findByUserIdAndTaskIdOrderByCreatedAtDesc(userId, taskId, PageRequest.of(0, 50))
                .stream().map(s -> SubmissionMapper.toDto(s, false)).toList();
    }

    @Transactional(readOnly = true)
    public List<SubmissionDto> recent(UUID userId, int limit) {
        return submissions.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, limit))
                .stream().map(s -> SubmissionMapper.toDto(s, false)).toList();
    }
}
