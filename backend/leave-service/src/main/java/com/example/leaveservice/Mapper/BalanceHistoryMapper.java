package com.example.leaveservice.Mapper;

import com.example.leaveservice.Entity.BalanceHistory;
import com.example.leaveservice.dto.response.BalanceHistoryResponse;

import java.math.BigDecimal;

public class BalanceHistoryMapper{

    // Entity -> DTO
    public static BalanceHistoryResponse toDto(BalanceHistory history) {
        return new BalanceHistoryResponse(
                history.getId(),
                history.getLeaveBalance().getEmployeeId(),
                history.getVariation(),
                history.getReason()
        );
    }
}

