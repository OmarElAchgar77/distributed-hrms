package com.example.notificationservice.Exceptions.AttendanceExceptions;

public class InvalidCheckOutTimeException extends RuntimeException {
    public InvalidCheckOutTimeException() {
        super("Invalid check-out time.");
    }
}
