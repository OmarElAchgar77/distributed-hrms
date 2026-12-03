package com.example.leaveservice.dto.request;

import jakarta.validation.constraints.NotBlank;

public record AbsenceJustificationRequest(
        @NotBlank
        String justification
) {
}