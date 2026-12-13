package com.buildproof.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.buildproof.domain.Language;
import com.buildproof.domain.SubmissionStatus;
import com.buildproof.judge0.GraderUnavailableException;
import com.buildproof.judge0.Judge0Executor;
import com.buildproof.judge0.Judge0Result;
import com.buildproof.service.SubmissionStore.Completion;
import com.buildproof.service.SubmissionStore.GradingJob;
import com.buildproof.service.SubmissionStore.TestOutcome;
import com.buildproof.service.SubmissionStore.TestSpec;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class GradingServiceTest {

    private final UUID id = UUID.randomUUID();
    private SubmissionStore store;
    private Judge0Executor judge0;
    private GradingService service;

    @BeforeEach
    void setUp() {
        store = mock(SubmissionStore.class);
        judge0 = mock(Judge0Executor.class);
        service = new GradingService(store, judge0);
    }

    private static Judge0Result ok(String stdout) {
        return new Judge0Result(3, "Accepted", stdout, "", "", "", 10, 1000);
    }

    private Completion graded() {
        ArgumentCaptor<Completion> c = ArgumentCaptor.forClass(Completion.class);
        verify(store).complete(eq(id), c.capture());
        return c.getValue();
    }

    private void job(TestSpec... tests) {
        when(store.startProcessing(id)).thenReturn(
                Optional.of(new GradingJob(id, Language.PYTHON, "print(1)", List.of(tests))));
    }

    @Test
    void allPassMeansAccepted() {
        job(new TestSpec(1, false, "a", "7"), new TestSpec(2, true, "b", "8"));
        when(judge0.execute(any(), any(), eq("a"))).thenReturn(ok("7\n"));
        when(judge0.execute(any(), any(), eq("b"))).thenReturn(ok("8"));
        service.grade(id);
        Completion c = graded();
        assertEquals(SubmissionStatus.ACCEPTED, c.status());
        assertTrue(c.outcomes().stream().allMatch(TestOutcome::passed));
    }

    @Test
    void wrongAnswerOnHiddenCaseRevealsNothing() {
        job(new TestSpec(1, false, "a", "7"), new TestSpec(2, true, "secret-in", "secret-out"));
        when(judge0.execute(any(), any(), eq("a"))).thenReturn(ok("7"));
        when(judge0.execute(any(), any(), eq("secret-in"))).thenReturn(ok("nope"));
        service.grade(id);
        Completion c = graded();
        assertEquals(SubmissionStatus.WRONG_ANSWER, c.status());
        TestOutcome hidden = c.outcomes().get(1);
        assertFalse(hidden.passed());
        assertNull(hidden.input());
        assertNull(hidden.expected());
        assertNull(hidden.actual());
    }

    @Test
    void compileErrorStopsEarlyAndKeepsMessage() {
        job(new TestSpec(1, false, "a", "7"), new TestSpec(2, false, "b", "8"));
        when(judge0.execute(any(), any(), any())).thenReturn(
                new Judge0Result(6, "Compilation Error", "", "", "Main.java:1: error", "", null, null));
        service.grade(id);
        Completion c = graded();
        assertEquals(SubmissionStatus.COMPILATION_ERROR, c.status());
        assertEquals(1, c.outcomes().size());
        assertEquals("Main.java:1: error", c.message());
    }

    @Test
    void graderDownIsInternalErrorWithRetryMessage() {
        job(new TestSpec(1, false, "a", "7"));
        when(judge0.execute(any(), any(), any())).thenThrow(new GraderUnavailableException("down", null));
        service.grade(id);
        Completion c = graded();
        assertEquals(SubmissionStatus.INTERNAL_ERROR, c.status());
        assertEquals(GradingService.GRADER_DOWN_MESSAGE, c.message());
    }

    @Test
    void statusMapping() {
        assertEquals(SubmissionStatus.TIME_LIMIT_EXCEEDED, GradingService.mapStatus(5));
        assertEquals(SubmissionStatus.RUNTIME_ERROR, GradingService.mapStatus(11));
        assertEquals(SubmissionStatus.RUNTIME_ERROR, GradingService.mapStatus(7));
        assertEquals(SubmissionStatus.INTERNAL_ERROR, GradingService.mapStatus(13));
        assertEquals(SubmissionStatus.INTERNAL_ERROR, GradingService.mapStatus(1));
    }

    @Test
    void alreadyHandledSubmissionIsSkipped() {
        when(store.startProcessing(id)).thenReturn(Optional.empty());
        service.grade(id);
        org.mockito.Mockito.verifyNoInteractions(judge0);
    }
}
