package com.example.leaveservice.dto.response;

import com.example.leaveservice.Entity.Enums.LeaveType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LeaveBalanceResponse(
        Long id,
        Long employeeId,
        LeaveType type,
        Integer year,
        BigDecimal initialBalance,
        BigDecimal earnedDays,
        BigDecimal daysUsed,
        BigDecimal pendingDays,
        BigDecimal availableBalance,
        LocalDateTime lastModified
) {}