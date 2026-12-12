package com.assessment.courseregistration.repository;

import com.assessment.courseregistration.model.Course;
import com.assessment.courseregistration.model.Enrollment;
import com.assessment.courseregistration.model.Learner;
import org.springframework.stereotype.Repository;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Repository
public class EnrollmentRepository {

    private Course course;
    private final Map<Long, Learner> learners = new LinkedHashMap<>();
    private final Map<Long, Enrollment> enrollments = new LinkedHashMap<>();
    private final Deque<Long> waitlist = new ArrayDeque<>();
    private final Set<Long> waitlistMembership = new LinkedHashSet<>();

    public void saveCourse(Course course) {
        this.course = course;
    }

    public Optional<Course> findCourse(Long courseId) {
        if (course != null && course.id().equals(courseId)) {
            return Optional.of(course);
        }
        return Optional.empty();
    }

    public void saveLearner(Learner learner) {
        learners.put(learner.id(), learner);
    }

    public Optional<Learner> findLearner(Long learnerId) {
        return Optional.ofNullable(learners.get(learnerId));
    }

    public boolean isEnrolled(Long learnerId) {
        return enrollments.containsKey(learnerId);
    }

    public boolean isWaiting(Long learnerId) {
        return waitlistMembership.contains(learnerId);
    }

    public void enroll(Enrollment enrollment) {
        enrollments.put(enrollment.learnerId(), enrollment);
    }

    public Optional<Enrollment> removeEnrollment(Long learnerId) {
        return Optional.ofNullable(enrollments.remove(learnerId));
    }

    public int enrolledCount() {
        return enrollments.size();
    }

    public List<Enrollment> findAllEnrollments() {
        return List.copyOf(enrollments.values());
    }

    public void addToWaitlist(Long learnerId) {
        if (waitlistMembership.add(learnerId)) {
            waitlist.addLast(learnerId);
        }
    }

    public Long pollWaitlist() {
        Long learnerId = waitlist.pollFirst();
        if (learnerId != null) {
            waitlistMembership.remove(learnerId);
        }
        return learnerId;
    }

    public List<Long> findWaitlist() {
        return List.copyOf(waitlist);
    }

    public int waitlistPosition(Long learnerId) {
        int position = 1;
        for (Long id : waitlist) {
            if (id.equals(learnerId)) {
                return position;
            }
            position++;
        }
        return -1;
    }
}
