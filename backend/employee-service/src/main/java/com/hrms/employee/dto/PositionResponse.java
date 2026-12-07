package com.hrms.employee.dto;

public record PositionResponse(
        Long id,
        String title,
        String description,
        long employeeCount
) {
}
