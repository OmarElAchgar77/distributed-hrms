package com.example.leaveservice.dto.response;

import com.example.leaveservice.Entity.Enums.LeaveType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record LeaveBalanceResponse(
        Long id,
        Long employeeId,
        Integer year,
        Double annualEntitlement,
        Double daysUsed,
        Double remainingBalance,
        List<BalanceHistoryResponse> histories
) {}