package com.dhrms.recruitment_service.dto;

import jakarta.validation.constraints.NotNull;

public record ApplicationRequest(
        @NotNull(message = "Job offer id is required") Long jobOfferId) {
}