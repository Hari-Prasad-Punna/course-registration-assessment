package com.assessment.courseregistration.model;

public record Course(Long id, String name, int capacity) {

    public Course {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Course id must be positive");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Course name is required");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Course capacity must be positive");
        }
    }
}
