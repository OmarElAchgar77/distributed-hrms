package com.example.leaveservice.Exceptions.AttendanceExceptions;

public class InvalidCheckOutTimeException extends RuntimeException {
    public InvalidCheckOutTimeException() {
        super("Invalid check-out time.");
    }
}
