package com.assessment.courseregistration.dto;

public record EnrollmentResponse(
        String status,
        String message,
        Long learnerId,
        Integer waitlistPosition
) {
}
