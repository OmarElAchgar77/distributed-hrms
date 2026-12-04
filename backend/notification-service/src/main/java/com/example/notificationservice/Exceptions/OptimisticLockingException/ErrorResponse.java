package com.example.notificationservice.Exceptions.OptimisticLockingException;

public class ErrorResponse extends RuntimeException {
    public ErrorResponse(String message) {
        super(message);
    }
}
