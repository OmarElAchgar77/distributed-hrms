package com.dhrms.recruitment_service.dto;

import com.dhrms.recruitment_service.domain.ApplicationStatus;

import java.time.LocalDate;

public record ApplicationResponse(
        Long id,
        Long candidateId,
        String candidateName,
        Long jobOfferId,
        String jobOfferTitle,
        LocalDate submittedAt,
        ApplicationStatus status) {
}