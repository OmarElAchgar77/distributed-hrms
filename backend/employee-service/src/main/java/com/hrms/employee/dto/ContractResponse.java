package com.hrms.employee.dto;

import com.hrms.employee.entity.ContractStatus;
import com.hrms.employee.entity.ContractType;

import java.time.LocalDate;

public record ContractResponse(
        Long id,
        Long employeeId,
        ContractType contractType,
        LocalDate startDate,
        LocalDate endDate,
        ContractStatus status
) {
}
