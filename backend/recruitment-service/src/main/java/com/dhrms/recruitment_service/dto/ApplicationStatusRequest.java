package com.dhrms.recruitment_service.dto;

import com.dhrms.recruitment_service.domain.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

public record ApplicationStatusRequest(
        @NotNull(message = "Status is required") ApplicationStatus status) {
}