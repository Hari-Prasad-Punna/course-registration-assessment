package com.assessment.courseregistration.controller;

import com.assessment.courseregistration.dto.CourseStatusResponse;
import com.assessment.courseregistration.dto.EnrollmentResponse;
import com.assessment.courseregistration.dto.RegisterLearnerRequest;
import com.assessment.courseregistration.model.Learner;
import com.assessment.courseregistration.service.EnrollmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping("/learners")
    @ResponseStatus(HttpStatus.CREATED)
    public Learner registerLearner(@Valid @RequestBody RegisterLearnerRequest request) {
        return enrollmentService.registerLearner(new Learner(
                request.learnerId(), request.name(), request.prerequisiteSatisfied()));
    }

    @PostMapping("/courses/{courseId}/enroll/{learnerId}")
    public EnrollmentResponse enroll(@PathVariable Long courseId, @PathVariable Long learnerId) {
        return enrollmentService.enroll(courseId, learnerId);
    }

    @DeleteMapping("/courses/{courseId}/enroll/{learnerId}")
    public EnrollmentResponse drop(@PathVariable Long courseId, @PathVariable Long learnerId) {
        return enrollmentService.drop(courseId, learnerId);
    }

    @GetMapping("/courses/{courseId}")
    public CourseStatusResponse getCourse(@PathVariable Long courseId) {
        return enrollmentService.getCourseStatus(courseId);
    }

    @GetMapping("/courses/{courseId}/waitlist")
    public List<Long> getWaitlist(@PathVariable Long courseId) {
        return enrollmentService.getWaitlist(courseId);
    }
}
