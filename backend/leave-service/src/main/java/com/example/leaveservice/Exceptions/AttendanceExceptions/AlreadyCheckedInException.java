package com.example.leaveservice.Exceptions.AttendanceExceptions;

public class AlreadyCheckedInException extends RuntimeException {
    public AlreadyCheckedInException() {
        super("You have already checked in today");
    }
}