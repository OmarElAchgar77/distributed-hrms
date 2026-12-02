package com.dhrms.recruitment_service.dto;

import com.dhrms.recruitment_service.domain.ProposalResponse;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProposalDto(
        Long id,
        Long applicationId,
        BigDecimal proposedSalary,
        LocalDate plannedStartDate,
        LocalDate sentDate,
        LocalDate responseDate,
        ProposalResponse response) {
}