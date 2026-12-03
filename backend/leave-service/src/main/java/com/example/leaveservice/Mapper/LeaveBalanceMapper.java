package com.example.leaveservice.Mapper;

import com.example.leaveservice.Entity.LeaveBalance;
import com.example.leaveservice.dto.response.LeaveBalanceResponse;

public class LeaveBalanceMapper {

    // Entity -> DTO
    public static LeaveBalanceResponse toDto(LeaveBalance leaveBalance) {
        return new LeaveBalanceResponse(
                leaveBalance.getId(),
                leaveBalance.getEmployeeId(),
                leaveBalance.getYear(),
                leaveBalance.getAnnualEntitlement(),
                leaveBalance.getDaysUsed(),
                leaveBalance.getRemainingBalance(),
                leaveBalance.getHistories()
                        .stream()
                        .map(BalanceHistoryMapper::toDto)
                        .toList()
        );
    }
}
