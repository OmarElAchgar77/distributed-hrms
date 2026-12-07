package com.hrms.employee.dto;

public record DepartmentEmployeeResponse(

        Long id,
        String firstName,
        String lastName,
        String email,
        String employeeNumber,
        String positionTitle,
        Long managerId,
        Boolean active

) {}
