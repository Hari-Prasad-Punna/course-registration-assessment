package com.assessment.courseregistration.service;

import com.assessment.courseregistration.dto.CourseStatusResponse;
import com.assessment.courseregistration.dto.EnrollmentResponse;
import com.assessment.courseregistration.exception.BusinessException;
import com.assessment.courseregistration.exception.ResourceNotFoundException;
import com.assessment.courseregistration.model.Course;
import com.assessment.courseregistration.model.Enrollment;
import com.assessment.courseregistration.model.Learner;
import com.assessment.courseregistration.repository.EnrollmentRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class EnrollmentService {

    private final EnrollmentRepository repository;

    public EnrollmentService(EnrollmentRepository repository) {
        this.repository = repository;
    }

    public synchronized Learner registerLearner(Learner learner) {
        if (repository.findLearner(learner.id()).isPresent()) {
            throw new BusinessException("Learner is already registered");
        }
        repository.saveLearner(learner);
        return learner;
    }

    public synchronized EnrollmentResponse enroll(Long courseId, Long learnerId) {
        getCourseOrThrow(courseId);
        Learner learner = getLearnerOrThrow(learnerId);

        if (repository.isEnrolled(learnerId)) {
            return new EnrollmentResponse("ALREADY_ENROLLED",
                    "Learner is already enrolled", learnerId, null);
        }

        if (repository.isWaiting(learnerId)) {
            return new EnrollmentResponse("ALREADY_WAITLISTED",
                    "Learner is already on the waitlist", learnerId,
                    repository.waitlistPosition(learnerId));
        }

        if (!learner.prerequisiteSatisfied()) {
            return new EnrollmentResponse("PREREQUISITE_FAILED",
                    "Learner does not satisfy the course prerequisite", learnerId, null);
        }

        Course course = getCourseOrThrow(courseId);
        if (repository.enrolledCount() < course.capacity()) {
            repository.enroll(new Enrollment(learnerId, Instant.now()));
            return new EnrollmentResponse("ENROLLED", "Enrollment successful", learnerId, null);
        }

        repository.addToWaitlist(learnerId);
        return new EnrollmentResponse("WAITLISTED", "Course is full; learner added to waitlist",
                learnerId, repository.waitlistPosition(learnerId));
    }

    public synchronized EnrollmentResponse drop(Long courseId, Long learnerId) {
        getCourseOrThrow(courseId);
        getLearnerOrThrow(learnerId);

        if (repository.removeEnrollment(learnerId).isEmpty()) {
            return new EnrollmentResponse("NOT_ENROLLED",
                    "Learner is not currently enrolled; no changes made", learnerId, null);
        }

        Long promotedLearnerId = promoteNextEligible();
        if (promotedLearnerId != null) {
            return new EnrollmentResponse("DROPPED_AND_PROMOTED",
                    "Enrollment dropped; learner " + promotedLearnerId + " was promoted",
                    learnerId, null);
        }

        return new EnrollmentResponse("DROPPED",
                "Enrollment dropped; no eligible learner was waiting", learnerId, null);
    }

    public synchronized CourseStatusResponse getCourseStatus(Long courseId) {
        Course course = getCourseOrThrow(courseId);
        List<Long> enrolledIds = repository.findAllEnrollments().stream()
                .map(Enrollment::learnerId).toList();
        List<Enrollment> enrollments = new ArrayList<>(repository.findAllEnrollments());
        return new CourseStatusResponse(course, enrolledIds.size(),
                course.capacity() - enrolledIds.size(), enrollments, repository.findWaitlist());
    }

    public synchronized List<Long> getWaitlist(Long courseId) {
        getCourseOrThrow(courseId);
        return repository.findWaitlist();
    }

    private Long promoteNextEligible() {
        Long learnerId;
        while ((learnerId = repository.pollWaitlist()) != null) {
            Learner learner = repository.findLearner(learnerId).orElse(null);
            // Policy: skip ineligible learners and continue to the next FIFO entry.
            if (learner != null && learner.prerequisiteSatisfied()) {
                repository.enroll(new Enrollment(learnerId, Instant.now()));
                return learnerId;
            }
        }
        return null;
    }

    private Course getCourseOrThrow(Long courseId) {
        return repository.findCourse(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found: " + courseId));
    }

    private Learner getLearnerOrThrow(Long learnerId) {
        return repository.findLearner(learnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Learner not found: " + learnerId));
    }
}
