package com.dhrms.recruitment_service.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProposalRequest(
        @NotNull(message = "Proposed salary is required")
        @DecimalMin(value = "0.01", message = "Salary must be positive")
        BigDecimal proposedSalary,

        @NotNull(message = "Planned start date is required")
        @FutureOrPresent(message = "Start date cannot be in the past")
        LocalDate plannedStartDate) {
}