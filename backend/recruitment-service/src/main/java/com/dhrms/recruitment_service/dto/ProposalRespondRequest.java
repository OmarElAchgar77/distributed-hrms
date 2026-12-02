package com.dhrms.recruitment_service.dto;

import com.dhrms.recruitment_service.domain.ProposalResponse;
import jakarta.validation.constraints.NotNull;

public record ProposalRespondRequest(
        @NotNull(message = "Response is required") ProposalResponse response) {
}