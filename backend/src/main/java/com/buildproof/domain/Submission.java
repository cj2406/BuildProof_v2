package com.buildproof.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "submission")
public class Submission extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Language language;

    @Column(name = "source_code", nullable = false, length = 20000)
    private String sourceCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SubmissionStatus status = SubmissionStatus.QUEUED;

    @Column(length = 5000)
    private String message;

    @Column(name = "passed_count", nullable = false)
    private int passedCount;

    @Column(name = "total_count", nullable = false)
    private int totalCount;

    @Column(name = "time_ms")
    private Integer timeMs;

    @Column(name = "memory_kb")
    private Integer memoryKb;

    @OneToMany(mappedBy = "submission", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<SubmissionResult> results = new ArrayList<>();

    protected Submission() {}

    public Submission(AppUser user, Task task, Language language, String sourceCode, int totalCount) {
        this.user = user;
        this.task = task;
        this.language = language;
        this.sourceCode = sourceCode;
        this.totalCount = totalCount;
    }

    public AppUser getUser() { return user; }
    public Task getTask() { return task; }
    public Language getLanguage() { return language; }
    public String getSourceCode() { return sourceCode; }
    public SubmissionStatus getStatus() { return status; }
    public String getMessage() { return message; }
    public int getPassedCount() { return passedCount; }
    public int getTotalCount() { return totalCount; }
    public Integer getTimeMs() { return timeMs; }
    public Integer getMemoryKb() { return memoryKb; }
    public List<SubmissionResult> getResults() { return results; }

    public void setStatus(SubmissionStatus status) { this.status = status; }
    public void setMessage(String message) { this.message = message; }
    public void setPassedCount(int passedCount) { this.passedCount = passedCount; }
    public void setTimeMs(Integer timeMs) { this.timeMs = timeMs; }
    public void setMemoryKb(Integer memoryKb) { this.memoryKb = memoryKb; }
}
