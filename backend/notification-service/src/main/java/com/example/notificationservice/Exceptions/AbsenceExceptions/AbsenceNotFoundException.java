package com.example.notificationservice.Exceptions.AbsenceExceptions;

public class AbsenceNotFoundException extends RuntimeException {

    public AbsenceNotFoundException(Long id) {
        super("Absence not found with id: " + id);
    }
}