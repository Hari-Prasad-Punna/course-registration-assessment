package com.assessment.courseregistration.model;

public record Learner(Long id, String name, boolean prerequisiteSatisfied) {

    public Learner {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Learner id must be positive");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Learner name is required");
        }
    }
}
