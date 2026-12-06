package com.dhrms.recruitment_service.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DegreeDto(
        Long id,
        @NotBlank(message = "Degree title is required")
        @Size(max = 200) String title,
        @Size(max = 200) String institution,
        @Min(value = 1950, message = "Invalid graduation year")
        @Max(value = 2100, message = "Invalid graduation year")
        Integer graduationYear) {
}