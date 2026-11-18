package com.example.leaveservice.dto.request;

import com.example.leaveservice.Entity.Enums.LeaveType;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record LeaveRequestDto(

        @NotNull
        LeaveType type,

        @NotNull
        LocalDate startDate,

        @NotNull
        LocalDate endDate,

        String reason
) {
}