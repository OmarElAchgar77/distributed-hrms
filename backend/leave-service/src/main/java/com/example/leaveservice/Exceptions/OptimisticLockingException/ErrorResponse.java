package com.example.leaveservice.Exceptions.OptimisticLockingException;

public class ErrorResponse extends RuntimeException {
    public ErrorResponse(String message) {
        super(message);
    }
}
