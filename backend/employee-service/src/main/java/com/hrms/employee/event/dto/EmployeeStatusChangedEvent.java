package com.hrms.employee.event.dto;

import java.time.LocalDate;

public record EmployeeStatusChangedEvent(
        Long employeeId,
        Boolean active,
        String changeReason,
        LocalDate effectiveDate
) {
}
