package com.buildproof.service;

import com.buildproof.domain.Language;
import com.buildproof.domain.Submission;
import com.buildproof.domain.SubmissionResult;
import com.buildproof.domain.SubmissionStatus;
import com.buildproof.repo.SubmissionRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Short database transactions around grading. Judge0 is never called while a transaction is open, so a slow
 * grader cannot tie up database connections.
 */
@Service
public class SubmissionStore {

    public record TestSpec(int position, boolean hidden, String input, String expected) {}

    public record GradingJob(UUID submissionId, Language language, String sourceCode, List<TestSpec> tests) {}

    public record TestOutcome(int position, boolean hidden, SubmissionStatus status, boolean passed,
                              String input, String expected, String actual, String stderr,
                              Integer timeMs, Integer memoryKb) {}

    public record Completion(SubmissionStatus status, String message, List<TestOutcome> outcomes) {}

    static final List<SubmissionStatus> PENDING = List.of(SubmissionStatus.QUEUED, SubmissionStatus.PROCESSING);
    private static final int COLUMN_LIMIT = 5000;

    private final SubmissionRepository submissions;

    public SubmissionStore(SubmissionRepository submissions) {
        this.submissions = submissions;
    }

    @Transactional
    public Optional<GradingJob> startProcessing(UUID id) {
        Submission s = submissions.findById(id).orElse(null);
        if (s == null || s.getStatus() != SubmissionStatus.QUEUED) return Optional.empty();
        s.setStatus(SubmissionStatus.PROCESSING);
        List<TestSpec> tests = s.getTask().getTestCases().stream()
                .map(t -> new TestSpec(t.getPosition(), t.isHidden(), t.getInput(), t.getExpectedOutput()))
                .toList();
        return Optional.of(new GradingJob(s.getId(), s.getLanguage(), s.getSourceCode(), tests));
    }

    @Transactional
    public void complete(UUID id, Completion c) {
        Submission s = submissions.findById(id).orElse(null);
        if (s == null || s.getStatus().isFinal()) return; // deleted, or already failed by the stale sweeper
        int passed = 0;
        int timeTotal = 0;
        boolean anyTime = false;
        Integer maxMemory = null;
        for (TestOutcome o : c.outcomes()) {
            if (o.passed()) passed++;
            if (o.timeMs() != null) { timeTotal += o.timeMs(); anyTime = true; }
            if (o.memoryKb() != null) maxMemory = maxMemory == null ? o.memoryKb() : Math.max(maxMemory, o.memoryKb());
            s.getResults().add(new SubmissionResult(s, o.position(), o.hidden(), o.status(), o.passed(),
                    clip(o.input()), clip(o.expected()), clip(o.actual()), clip(o.stderr()),
                    o.timeMs(), o.memoryKb()));
        }
        s.setPassedCount(passed);
        s.setTimeMs(anyTime ? timeTotal : null);
        s.setMemoryKb(maxMemory);
        s.setMessage(clip(c.message()));
        s.setStatus(c.status());
    }

    /** Marks submissions stuck in QUEUED/PROCESSING (e.g. the app restarted mid-grading) as failed. */
    @Transactional
    public int failStale(Instant cutoff) {
        return submissions.failStale(SubmissionStatus.INTERNAL_ERROR,
                "Grading did not finish. Please submit again.", Instant.now(), cutoff, PENDING);
    }

    private static String clip(String s) {
        if (s == null) return null;
        return s.length() <= COLUMN_LIMIT ? s : s.substring(0, COLUMN_LIMIT - 20) + "\n...truncated...";
    }
}
