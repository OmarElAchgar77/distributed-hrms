package com.dhrms.recruitment_service.dto;

import com.dhrms.recruitment_service.domain.EducationLevel;
import com.dhrms.recruitment_service.domain.OfferStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

public record JobOfferResponse(
        Long id,
        String title,
        String description,
        String category,
        EducationLevel educationLevel,
        String requiredExperience,
        String duration,
        Integer numberOfPositions,
        LocalDate deadline,
        OfferStatus status,
        Long createdById,
        Long managerId,
        Set<String> skills,
        LocalDateTime createdAt) {
}