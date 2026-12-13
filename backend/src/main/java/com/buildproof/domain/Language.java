package com.buildproof.domain;

import java.util.Optional;

public enum Language {
    JAVA("java", "Java"),
    JAVASCRIPT("javascript", "JavaScript"),
    PYTHON("python", "Python");

    private final String id;
    private final String label;

    Language(String id, String label) {
        this.id = id;
        this.label = label;
    }

    /** Lower-case id used in the API and in application.yml (java, javascript, python). */
    public String getId() { return id; }
    public String getLabel() { return label; }

    public static Optional<Language> fromId(String id) {
        if (id == null) return Optional.empty();
        String needle = id.trim().toLowerCase();
        for (Language l : values()) {
            if (l.id.equals(needle)) return Optional.of(l);
        }
        return Optional.empty();
    }
}
