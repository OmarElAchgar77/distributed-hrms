package com.example.leaveservice.Exceptions.LeaveBalanceExceptions;

public class InvalidBalanceAdjustmentException extends RuntimeException {
    public InvalidBalanceAdjustmentException() {
        super(
                "Adjustment would make the remaining balance negative"
        );
    }
}
