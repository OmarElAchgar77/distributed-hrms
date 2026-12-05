package com.hrms.employee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record UpdateEmployeeStatusRequest(

        @NotNull
        Boolean active,

        String changeReason,

        LocalDate effectiveDate

) {}
