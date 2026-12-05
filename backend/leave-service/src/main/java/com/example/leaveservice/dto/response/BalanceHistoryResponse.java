package com.example.leaveservice.dto.response;

import com.example.leaveservice.Entity.Enums.LeaveType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BalanceHistoryResponse(
        Long id,
        Long employeeId,
        double variation,
        String reason
) {}