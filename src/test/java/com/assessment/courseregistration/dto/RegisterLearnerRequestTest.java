package com.assessment.courseregistration.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RegisterLearnerRequestTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @AfterAll
    static void closeValidatorFactory() {
        // The default factory is provider-managed for this short test suite.
    }

    @Test
    void acceptsValidRegistrationRequest() {
        RegisterLearnerRequest request = new RegisterLearnerRequest(1007L, "Nikhil", true);

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsNullAndNonPositiveLearnerIds() {
        assertFalse(validator.validate(new RegisterLearnerRequest(null, "Nikhil", true)).isEmpty());
        assertFalse(validator.validate(new RegisterLearnerRequest(0L, "Nikhil", true)).isEmpty());
        assertFalse(validator.validate(new RegisterLearnerRequest(-1L, "Nikhil", true)).isEmpty());
    }

    @Test
    void rejectsNullOrBlankName() {
        assertFalse(validator.validate(new RegisterLearnerRequest(1007L, null, true)).isEmpty());
        assertFalse(validator.validate(new RegisterLearnerRequest(1007L, " ", true)).isEmpty());
    }

    @Test
    void rejectsMissingPrerequisiteFlag() {
        assertFalse(validator.validate(new RegisterLearnerRequest(1007L, "Nikhil", null)).isEmpty());
    }

    @Test
    void prerequisiteFlagIsRetained() {
        assertTrue(new RegisterLearnerRequest(1007L, "Nikhil", true).prerequisiteSatisfied());
        assertFalse(new RegisterLearnerRequest(1008L, "Meera", false).prerequisiteSatisfied());
    }
}
