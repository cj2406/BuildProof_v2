package com.buildproof.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "track")
public class Track extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 1000)
    private String description;

    @OneToMany(mappedBy = "track", cascade = CascadeType.REMOVE)
    @OrderBy("position ASC")
    private List<Task> tasks = new ArrayList<>();

    protected Track() {}

    public Track(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public List<Task> getTasks() { return tasks; }
    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
}
