package com.dhrms.recruitment_service.dto;

import jakarta.validation.constraints.NotNull;

public record OnboardingRequest(
        @NotNull(message = "Proposal id is required") Long proposalId) {
}