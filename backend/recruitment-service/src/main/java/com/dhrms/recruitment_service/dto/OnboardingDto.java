package com.dhrms.recruitment_service.dto;

import com.dhrms.recruitment_service.domain.OnboardingStatus;

import java.time.LocalDate;
import java.util.List;

public record OnboardingDto(
        Long id,
        Long proposalId,
        Long applicationId,
        String candidateName,
        Long createdEmployeeId,
        LocalDate createdDate,
        OnboardingStatus status,
        List<String> completedSteps) {
}