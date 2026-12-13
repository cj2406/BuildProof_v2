package com.buildproof.service;

import com.buildproof.domain.SubmissionStatus;
import com.buildproof.judge0.GraderUnavailableException;
import com.buildproof.judge0.Judge0Executor;
import com.buildproof.judge0.Judge0Result;
import com.buildproof.service.SubmissionStore.Completion;
import com.buildproof.service.SubmissionStore.GradingJob;
import com.buildproof.service.SubmissionStore.TestOutcome;
import com.buildproof.service.SubmissionStore.TestSpec;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/** Runs a submission against every test case through Judge0 and stores the outcome. */
@Service
public class GradingService {

    static final String GRADER_DOWN_MESSAGE =
            "The code runner is unavailable right now. Your code is saved. Please try again in a moment.";

    private static final Logger log = LoggerFactory.getLogger(GradingService.class);

    private final SubmissionStore store;
    private final Judge0Executor judge0;

    public GradingService(SubmissionStore store, Judge0Executor judge0) {
        this.store = store;
        this.judge0 = judge0;
    }

    public void grade(UUID submissionId) {
        Optional<GradingJob> maybe = store.startProcessing(submissionId);
        if (maybe.isEmpty()) return;
        GradingJob job = maybe.get();

        List<TestOutcome> outcomes = new ArrayList<>();
        SubmissionStatus forced = null;
        String message = null;
        try {
            for (TestSpec test : job.tests()) {
                Judge0Result r = judge0.execute(job.language(), job.sourceCode(), test.input());
                TestOutcome outcome = toOutcome(test, r);
                outcomes.add(outcome);
                if (outcome.status() == SubmissionStatus.COMPILATION_ERROR) {
                    forced = SubmissionStatus.COMPILATION_ERROR;
                    message = firstNonBlank(r.compileOutput(), r.message(), "Compilation failed");
                    break; // the same compile error would repeat on every remaining test
                }
                if (outcome.status() == SubmissionStatus.INTERNAL_ERROR) {
                    forced = SubmissionStatus.INTERNAL_ERROR;
                    message = "The grader hit an internal error. Please try again.";
                    break;
                }
            }
        } catch (GraderUnavailableException e) {
            log.warn("Grader unavailable while grading {}: {}", submissionId, e.getMessage());
            forced = SubmissionStatus.INTERNAL_ERROR;
            message = GRADER_DOWN_MESSAGE;
        } catch (RuntimeException e) {
            log.error("Unexpected error while grading {}", submissionId, e);
            forced = SubmissionStatus.INTERNAL_ERROR;
            message = "Unexpected error while grading. Please try again.";
        }

        SubmissionStatus overall = forced != null ? forced
                : outcomes.stream().filter(o -> !o.passed()).map(TestOutcome::status).findFirst()
                        .orElse(SubmissionStatus.ACCEPTED);
        try {
            store.complete(submissionId, new Completion(overall, message, outcomes));
        } catch (RuntimeException e) {
            log.error("Could not save grading result for {}", submissionId, e);
        }
    }

    /** Safety net: anything stuck pending for 10 minutes is failed so the UI never waits forever. */
    @Scheduled(fixedDelay = 30_000, initialDelay = 5_000)
    public void sweepStale() {
        try {
            int n = store.failStale(Instant.now().minus(Duration.ofMinutes(10)));
            if (n > 0) log.warn("Marked {} stale submission(s) as failed", n);
        } catch (RuntimeException e) {
            log.warn("Stale submission sweep failed: {}", e.toString());
        }
    }

    static TestOutcome toOutcome(TestSpec test, Judge0Result r) {
        SubmissionStatus status = mapStatus(r.statusId());
        boolean passed = false;
        if (status == SubmissionStatus.ACCEPTED || status == SubmissionStatus.WRONG_ANSWER) {
            passed = OutputComparator.matches(test.expected(), r.stdout());
            status = passed ? SubmissionStatus.ACCEPTED : SubmissionStatus.WRONG_ANSWER;
        }
        if (test.hidden()) {
            return new TestOutcome(test.position(), true, status, passed, null, null, null, null,
                    r.timeMs(), r.memoryKb());
        }
        String stderr = firstNonBlank(r.stderr(), r.compileOutput(), r.message(), null);
        return new TestOutcome(test.position(), false, status, passed, test.input(), test.expected(),
                r.stdout(), stderr, r.timeMs(), r.memoryKb());
    }

    /** Judge0 status id to our status. 3/4 mean the program ran; the caller then compares output. */
    static SubmissionStatus mapStatus(int judge0StatusId) {
        if (judge0StatusId == 3) return SubmissionStatus.ACCEPTED;
        if (judge0StatusId == 4) return SubmissionStatus.WRONG_ANSWER;
        if (judge0StatusId == 5) return SubmissionStatus.TIME_LIMIT_EXCEEDED;
        if (judge0StatusId == 6) return SubmissionStatus.COMPILATION_ERROR;
        if ((judge0StatusId >= 7 && judge0StatusId <= 12) || judge0StatusId == 14) return SubmissionStatus.RUNTIME_ERROR;
        return SubmissionStatus.INTERNAL_ERROR; // 13, still queued/processing, or anything unknown
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return null;
    }
}
