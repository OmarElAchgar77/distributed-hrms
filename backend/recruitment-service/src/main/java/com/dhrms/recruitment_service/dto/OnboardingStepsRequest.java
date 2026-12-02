package com.dhrms.recruitment_service.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.List;

public record OnboardingStepsRequest(
        @NotNull(message = "Steps are required")
        List<@Pattern(regexp = "^[A-Z_]{1,50}$",
                message = "Step names must be UPPER_SNAKE_CASE (e.g. CONTRACT_SIGNED)") String> steps) {
}