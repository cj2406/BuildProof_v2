package com.buildproof.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "starter_code")
public class StarterCode extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Language language;

    @Column(nullable = false, length = 20000)
    private String code;

    protected StarterCode() {}

    public StarterCode(Task task, Language language, String code) {
        this.task = task;
        this.language = language;
        this.code = code;
    }

    public Language getLanguage() { return language; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
}
