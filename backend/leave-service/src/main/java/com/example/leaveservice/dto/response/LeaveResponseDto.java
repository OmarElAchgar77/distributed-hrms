package com.example.leaveservice.dto.response;

import com.example.leaveservice.Entity.Enums.LeaveStatus;
import com.example.leaveservice.Entity.Enums.LeaveType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record LeaveResponseDto(
        Long id,
        Long employeeId,
        LeaveType type,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal numberOfDays,
        String reason,
        LeaveStatus status,
        String rejectionReason,
        LocalDateTime createdAt,
        LocalDateTime decisionDate
) {}