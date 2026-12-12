package com.assessment.courseregistration.model;

import java.time.Instant;

public record Enrollment(Long learnerId, Instant enrolledAt) {
}
