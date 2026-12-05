package com.hrms.employee.event.dto;

import java.time.LocalDate;

public record EmployeeDocumentUploadedEvent(
        Long documentId,
        Long employeeId,
        String documentType,
        LocalDate uploadedDate
) {
}
