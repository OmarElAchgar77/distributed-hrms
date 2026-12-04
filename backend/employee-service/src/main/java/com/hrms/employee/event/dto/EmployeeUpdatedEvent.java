package com.hrms.employee.event.dto;

public record EmployeeUpdatedEvent(
        Long employeeId,
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        String address
) {
}
