package com.assessment.courseregistration.dto;

import com.assessment.courseregistration.model.Course;
import com.assessment.courseregistration.model.Enrollment;

import java.util.List;

public record CourseStatusResponse(
        Course course,
        int enrolledCount,
        int availableSeats,
        List<Enrollment> enrolled,
        List<Long> waitlist
) {
}
