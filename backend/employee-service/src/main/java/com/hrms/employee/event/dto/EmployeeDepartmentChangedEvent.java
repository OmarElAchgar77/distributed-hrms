package com.hrms.employee.event.dto;

import java.time.LocalDate;

public record EmployeeDepartmentChangedEvent(
        Long employeeId,
        Long previousDepartmentId,
        Long newDepartmentId,
        LocalDate effectiveDate
) {
}
