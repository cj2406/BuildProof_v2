package com.buildproof.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Outcome of one test case within a submission. Hidden cases store no input or output at all. */
@Entity
@Table(name = "submission_result")
public class SubmissionResult extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false)
    private Submission submission;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private boolean hidden;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SubmissionStatus status;

    @Column(nullable = false)
    private boolean passed;

    @Column(length = 5000)
    private String input;

    @Column(name = "expected_output", length = 5000)
    private String expectedOutput;

    @Column(name = "actual_output", length = 5000)
    private String actualOutput;

    @Column(length = 5000)
    private String stderr;

    @Column(name = "time_ms")
    private Integer timeMs;

    @Column(name = "memory_kb")
    private Integer memoryKb;

    protected SubmissionResult() {}

    public SubmissionResult(Submission submission, int position, boolean hidden, SubmissionStatus status,
                            boolean passed, String input, String expectedOutput, String actualOutput,
                            String stderr, Integer timeMs, Integer memoryKb) {
        this.submission = submission;
        this.position = position;
        this.hidden = hidden;
        this.status = status;
        this.passed = passed;
        this.input = input;
        this.expectedOutput = expectedOutput;
        this.actualOutput = actualOutput;
        this.stderr = stderr;
        this.timeMs = timeMs;
        this.memoryKb = memoryKb;
    }

    public int getPosition() { return position; }
    public boolean isHidden() { return hidden; }
    public SubmissionStatus getStatus() { return status; }
    public boolean isPassed() { return passed; }
    public String getInput() { return input; }
    public String getExpectedOutput() { return expectedOutput; }
    public String getActualOutput() { return actualOutput; }
    public String getStderr() { return stderr; }
    public Integer getTimeMs() { return timeMs; }
    public Integer getMemoryKb() { return memoryKb; }
}
