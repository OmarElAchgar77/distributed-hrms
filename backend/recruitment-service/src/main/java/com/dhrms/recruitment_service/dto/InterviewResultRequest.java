package com.dhrms.recruitment_service.dto;

import com.dhrms.recruitment_service.domain.InterviewResult;
import jakarta.validation.constraints.NotNull;

public record InterviewResultRequest(
        @NotNull(message = "Result is required") InterviewResult result,
        String evaluation,
        String comments) {
}