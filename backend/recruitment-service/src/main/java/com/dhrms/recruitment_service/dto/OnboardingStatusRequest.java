package com.dhrms.recruitment_service.dto;

import com.dhrms.recruitment_service.domain.OnboardingStatus;
import jakarta.validation.constraints.NotNull;

public record OnboardingStatusRequest(
        @NotNull(message = "Status is required") OnboardingStatus status) {
}