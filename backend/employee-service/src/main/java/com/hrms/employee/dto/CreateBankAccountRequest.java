package com.hrms.employee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateBankAccountRequest(

        @NotBlank
        @Size(max = 255)
        String bankName,

        @NotBlank
        @Size(max = 255)
        String bankAccountNumber

) {}
