package com.hrms.employee.event.dto;

public record EmployeeManagerChangedEvent(
        Long employeeId,
        Long previousManagerId,
        Long newManagerId
) {
}
