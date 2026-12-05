package com.hrms.employee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdatePositionRequest(
        @NotBlank
        @Size(max = 255)
        String title,

        String description
) {
}
