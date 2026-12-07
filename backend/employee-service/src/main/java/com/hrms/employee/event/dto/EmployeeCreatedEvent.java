package com.hrms.employee.event.dto;

import java.time.LocalDate;

public record EmployeeCreatedEvent(
        Long employeeId,
        String employeeNumber,
        String firstName,
        String lastName,
        String email,
        Long departmentId,
        Long positionId,
        Long managerId,
        LocalDate hireDate,
        Boolean active
) {
}
