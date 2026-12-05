package com.hrms.employee.dto;

public record DepartmentResponse(
        Long id,
        String name,
        String description,
        Long headEmployeeId,
        long employeeCount
) {
}
