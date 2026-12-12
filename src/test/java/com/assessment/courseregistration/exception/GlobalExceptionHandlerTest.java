
package com.assessment.courseregistration.exception;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;
    private LocalValidatorFactoryBean validator;

    @BeforeEach
    void setUp() {
        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = standaloneSetup(new ExceptionTestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @AfterEach
    void tearDown() {
        validator.close();
    }

    @Test
    void mapsResourceNotFoundTo404() throws Exception {
        mockMvc.perform(get("/test-exceptions/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Course not found: 999"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void mapsBusinessExceptionTo409() throws Exception {
        mockMvc.perform(get("/test-exceptions/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message")
                        .value("Learner is already registered"));
    }

    @Test
    void mapsIllegalArgumentExceptionTo400() throws Exception {
        mockMvc.perform(get("/test-exceptions/bad-request"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Invalid course capacity"));
    }

    @Test
    void mapsBeanValidationFailureTo400() throws Exception {
        mockMvc.perform(post("/test-exceptions/validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": " "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value(containsString("name")));
    }

    @Test
    void mapsPathVariableTypeMismatchToClearBadRequest() throws Exception {
        mockMvc.perform(get("/test-exceptions/type-mismatch/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message")
                        .value("learnerId must be a valid number"));
    }

    @Test
    void mapsInvalidJsonFieldTypeToClearBadRequest() throws Exception {
        mockMvc.perform(post("/test-exceptions/invalid-json")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "learnerId": "abc"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message")
                        .value("Invalid request body. Please check the supplied values."));
    }

    @RestController
    static class ExceptionTestController {

        @GetMapping("/test-exceptions/type-mismatch/{learnerId}")
        String typeMismatch(@PathVariable Long learnerId) {
            return learnerId.toString();
        }

        @PostMapping("/test-exceptions/invalid-json")
        String invalidJson(@RequestBody NumericRequest request) {
            return request.learnerId().toString();
        }

        @GetMapping("/test-exceptions/not-found")
        String notFound() {
            throw new ResourceNotFoundException("Course not found: 999");
        }

        @GetMapping("/test-exceptions/conflict")
        String conflict() {
            throw new BusinessException("Learner is already registered");
        }

        @GetMapping("/test-exceptions/bad-request")
        String badRequest() {
            throw new IllegalArgumentException("Invalid course capacity");
        }

        @PostMapping("/test-exceptions/validation")
        String validation(@Valid @RequestBody ValidationRequest request) {
            return request.name();
        }
    }

    record NumericRequest(Long learnerId) {
    }

    record ValidationRequest(@NotBlank String name) {
    }
}
