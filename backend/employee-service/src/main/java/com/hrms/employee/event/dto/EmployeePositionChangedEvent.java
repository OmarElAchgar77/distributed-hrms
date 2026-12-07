package com.hrms.employee.event.dto;

import java.time.LocalDate;

public record EmployeePositionChangedEvent(
        Long employeeId,
        Long previousPositionId,
        Long newPositionId,
        LocalDate effectiveDate
) {
}
