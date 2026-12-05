package com.example.leaveservice.Exceptions.LeaveBalanceExceptions;

import com.example.leaveservice.Entity.LeaveBalance;

public class InsufficientLeaveBalanceException extends RuntimeException {
    public InsufficientLeaveBalanceException(LeaveBalance balance , double requestedDays) {
        super("Insufficient leave balance. Available: "
                + balance.getRemainingBalance() +
                ", Requested: " + requestedDays
        );
    }
}
