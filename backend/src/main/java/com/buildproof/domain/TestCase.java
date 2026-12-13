package com.buildproof.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "test_case")
public class TestCase extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false, length = 5000)
    private String input;

    @Column(name = "expected_output", nullable = false, length = 5000)
    private String expectedOutput;

    /** Hidden cases are graded but their input and expected output are never sent to learners. */
    @Column(nullable = false)
    private boolean hidden;

    protected TestCase() {}

    public TestCase(Task task, int position, String input, String expectedOutput, boolean hidden) {
        this.task = task;
        this.position = position;
        this.input = input;
        this.expectedOutput = expectedOutput;
        this.hidden = hidden;
    }

    public int getPosition() { return position; }
    public String getInput() { return input; }
    public String getExpectedOutput() { return expectedOutput; }
    public boolean isHidden() { return hidden; }
}
