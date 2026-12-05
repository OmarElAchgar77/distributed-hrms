package com.hrms.employee.dto;

import java.time.LocalDate;

public record EmployeeDocumentResponse(
        Long id,
        Long employeeId,
        String documentType,
        String fileName,
        LocalDate uploadedDate
) {
}
