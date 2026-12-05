package com.example.leaveservice.Exceptions.AbsenceExceptions;

public class AbsenceNotFoundException extends RuntimeException {

    public AbsenceNotFoundException(Long id) {
        super("Absence not found with id: " + id);
    }
}