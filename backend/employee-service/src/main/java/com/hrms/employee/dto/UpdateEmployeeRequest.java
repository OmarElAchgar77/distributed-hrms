
package com.hrms.employee.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public record UpdateEmployeeRequest(

    @NotBlank
    @Size(max = 255)
    String firstName,

    @NotBlank
    @Size(max = 255)
    String lastName,

    @NotBlank
    @Email
    @Size(max = 255)
    String email,

    @Size(max = 255)
    String phoneNumber,

    @NotBlank
    @Size(max = 255)
    String employeeNumber,

    @Past
    LocalDate birthDate,

    @Size(max = 255)
    String address,

    @NotNull
    @PastOrPresent
    LocalDate hireDate,

    @NotNull
    Long departmentId,

    @NotNull
    Long positionId,

    Long managerId

) {}
