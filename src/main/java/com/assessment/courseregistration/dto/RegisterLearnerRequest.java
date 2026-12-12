package com.assessment.courseregistration.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record RegisterLearnerRequest(
        @NotNull @Positive Long learnerId,
        @NotBlank String name,
        @NotNull Boolean prerequisiteSatisfied
) {
}
