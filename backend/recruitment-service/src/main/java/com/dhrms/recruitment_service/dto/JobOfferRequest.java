package com.dhrms.recruitment_service.dto;

import com.dhrms.recruitment_service.domain.EducationLevel;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Set;

public record JobOfferRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must not exceed 200 characters")
        String title,

        String description,

        @Size(max = 100, message = "Category must not exceed 100 characters")
        String category,

        EducationLevel educationLevel,

        @Size(max = 100, message = "Required experience must not exceed 100 characters")
        String requiredExperience,

        @Size(max = 100, message = "Duration must not exceed 100 characters")
        String duration,

        @Min(value = 1, message = "Number of positions must be at least 1")
        Integer numberOfPositions,

        @Future(message = "Deadline must be in the future")
        LocalDate deadline,

        Long createdById,

        Long managerId,

        Set<String> skills) {
}