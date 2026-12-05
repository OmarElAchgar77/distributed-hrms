package com.hrms.employee.dto;

public record BankAccountResponse(
        Long id,
        Long employeeId,
        String bankName,
        String bankAccountNumber
) {}

