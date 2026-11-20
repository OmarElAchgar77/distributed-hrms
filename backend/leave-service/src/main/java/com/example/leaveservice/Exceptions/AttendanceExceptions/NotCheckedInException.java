package com.example.leaveservice.Exceptions.AttendanceExceptions;

public class NotCheckedInException extends RuntimeException {
    public NotCheckedInException() {
        super(
                "You have not checked in today. Please check in before checking out."
        );
    }
}
