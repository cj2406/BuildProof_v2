package com.buildproof.service;

import java.util.UUID;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Starts grading only after the submission row is committed, on a background thread. */
@Component
public class GradingTrigger {

    public record SubmissionCreated(UUID submissionId) {}

    private final GradingService grading;

    public GradingTrigger(GradingService grading) {
        this.grading = grading;
    }

    @Async("gradingExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSubmissionCreated(SubmissionCreated event) {
        grading.grade(event.submissionId());
    }
}
