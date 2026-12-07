package com.hrms.employee.dto;

import java.time.LocalDate;

public record EmployeeResponse(

    Long id,
    String keycloakId,

    String firstName,
    String lastName,
    String email,
    String phoneNumber,

    String employeeNumber,
    LocalDate birthDate,
    String address,
    LocalDate hireDate,

    Long departmentId,
    String departmentName,

    Long positionId,
    String positionTitle,

    Long managerId,

    Boolean active

) {}