package com.buildproof.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "task")
public class Task extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "track_id", nullable = false)
    private Track track;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 20000)
    private String instructions;

    @Column(nullable = false)
    private int position;

    @OneToMany(mappedBy = "task", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StarterCode> starterCode = new ArrayList<>();

    @OneToMany(mappedBy = "task", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<TestCase> testCases = new ArrayList<>();

    protected Task() {}

    public Task(Track track, String title, String instructions, int position) {
        this.track = track;
        this.title = title;
        this.instructions = instructions;
        this.position = position;
    }

    public Track getTrack() { return track; }
    public String getTitle() { return title; }
    public String getInstructions() { return instructions; }
    public int getPosition() { return position; }
    public List<StarterCode> getStarterCode() { return starterCode; }
    public List<TestCase> getTestCases() { return testCases; }
    public void setTitle(String title) { this.title = title; }
    public void setInstructions(String instructions) { this.instructions = instructions; }
    public void setPosition(int position) { this.position = position; }
}
