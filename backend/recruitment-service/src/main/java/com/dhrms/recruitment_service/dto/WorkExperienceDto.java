package com.dhrms.recruitment_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record WorkExperienceDto(
        Long id,
        @NotBlank(message = "Job title is required")
        @Size(max = 150) String jobTitle,
        @Size(max = 150) String company,
        LocalDate startDate,
        LocalDate endDate,
        String description) {
}