package com.dhrms.recruitment_service.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public record InterviewRequest(
        @NotNull(message = "Interview date is required")
        @FutureOrPresent(message = "Interview date cannot be in the past")
        LocalDate interviewDate,

        @NotNull(message = "Interview time is required")
        LocalTime interviewTime,

        @Size(max = 200) String location,
        @Size(max = 500) String videoLink,
        String instructions,
        Long interviewerId) {
}