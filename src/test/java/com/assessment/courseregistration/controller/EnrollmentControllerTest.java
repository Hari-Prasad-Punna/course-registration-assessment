package com.assessment.courseregistration.controller;

import com.assessment.courseregistration.dto.CourseStatusResponse;
import com.assessment.courseregistration.dto.EnrollmentResponse;
import com.assessment.courseregistration.exception.GlobalExceptionHandler;
import com.assessment.courseregistration.model.Course;
import com.assessment.courseregistration.model.Enrollment;
import com.assessment.courseregistration.model.Learner;
import com.assessment.courseregistration.service.EnrollmentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class EnrollmentControllerTest {

    private EnrollmentService service;
    private MockMvc mockMvc;
    private LocalValidatorFactoryBean validator;

    @BeforeEach
    void setUp() {
        service = mock(EnrollmentService.class);
        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = standaloneSetup(new EnrollmentController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @AfterEach
    void tearDown() {
        validator.close();
    }

    @Test
    void registerLearnerReturnsCreatedAndDelegatesToService() throws Exception {
        Learner learner = new Learner(1007L, "Nikhil", true);
        when(service.registerLearner(learner)).thenReturn(learner);

        mockMvc.perform(post("/api/learners")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "learnerId": 1007,
                                  "name": "Nikhil",
                                  "prerequisiteSatisfied": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1007))
                .andExpect(jsonPath("$.name").value("Nikhil"))
                .andExpect(jsonPath("$.prerequisiteSatisfied").value(true));

        verify(service).registerLearner(learner);
    }

    @Test
    void registerLearnerReturnsBadRequestWhenRequestIsInvalid() throws Exception {
        mockMvc.perform(post("/api/learners")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "learnerId": 0,
                                  "name": " ",
                                  "prerequisiteSatisfied": true
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        verifyNoInteractions(service);
    }


    @Test
    void registerLearnerReturnsClearBadRequestWhenLearnerIdIsNotNumeric() throws Exception {
        mockMvc.perform(post("/api/learners")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "learnerId": "abc",
                                  "name": "Learner Six",
                                  "prerequisiteSatisfied": true
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Invalid request body. Please check the supplied values."));

        verifyNoInteractions(service);
    }

    @Test
    void enrollEndpointReturnsServiceResponse() throws Exception {
        when(service.enroll(101L, 1001L))
                .thenReturn(new EnrollmentResponse(
                        "ENROLLED", "Enrollment successful", 1001L, null));

        mockMvc.perform(post("/api/courses/101/enroll/1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENROLLED"))
                .andExpect(jsonPath("$.learnerId").value(1001));

        verify(service).enroll(101L, 1001L);
    }

    @Test
    void dropEndpointReturnsServiceResponse() throws Exception {
        when(service.drop(101L, 1001L))
                .thenReturn(new EnrollmentResponse(
                        "DROPPED_AND_PROMOTED",
                        "Enrollment dropped; learner 1002 was promoted",
                        1001L, null));

        mockMvc.perform(delete("/api/courses/101/enroll/1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DROPPED_AND_PROMOTED"))
                .andExpect(jsonPath("$.learnerId").value(1001));

        verify(service).drop(101L, 1001L);
    }

    @Test
    void getCourseEndpointReturnsCourseStatus() throws Exception {
        CourseStatusResponse response = new CourseStatusResponse(
                new Course(101L, "Java Advanced Programming", 3),
                1,
                2,
                List.of(new Enrollment(1001L, Instant.parse("2026-01-01T10:00:00Z"))),
                List.of(1002L));

        when(service.getCourseStatus(101L)).thenReturn(response);

        mockMvc.perform(get("/api/courses/101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.course.id").value(101))
                .andExpect(jsonPath("$.course.capacity").value(3))
                .andExpect(jsonPath("$.enrolledCount").value(1))
                .andExpect(jsonPath("$.availableSeats").value(2))
                .andExpect(jsonPath("$.waitlist[0]").value(1002));

        verify(service).getCourseStatus(101L);
    }

    @Test
    void getWaitlistEndpointReturnsFifoLearnerIds() throws Exception {
        when(service.getWaitlist(101L)).thenReturn(List.of(1004L, 1005L));

        mockMvc.perform(get("/api/courses/101/waitlist"))
                .andExpect(status().isOk())
                .andExpect(content().json("[1004,1005]"));

        verify(service).getWaitlist(101L);
    }

    @Test
    void enrollEndpointReturnsClearBadRequestWhenLearnerIdIsNotNumeric() throws Exception {
        mockMvc.perform(post("/api/courses/101/enroll/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("learnerId must be a valid number"));

        verifyNoInteractions(service);
    }

    @Test
    void enrollEndpointReturnsClearBadRequestWhenCourseIdIsNotNumeric() throws Exception {
        mockMvc.perform(post("/api/courses/abc/enroll/1001"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("courseId must be a valid number"));

        verifyNoInteractions(service);
    }

}
