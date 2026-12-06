package com.dhrms.recruitment_service.dto;

import com.dhrms.recruitment_service.domain.OfferStatus;
import jakarta.validation.constraints.NotNull;

public record StatusUpdateRequest(
        @NotNull(message = "Status is required")
        OfferStatus status) {
}