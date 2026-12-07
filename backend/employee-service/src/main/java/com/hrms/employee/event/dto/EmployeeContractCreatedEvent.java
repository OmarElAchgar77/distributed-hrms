
package com.hrms.employee.event.dto;

import com.hrms.employee.entity.ContractType;

import java.time.LocalDate;

public record EmployeeContractCreatedEvent(
        Long contractId,
        Long employeeId,
        ContractType contractType,
        LocalDate startDate,
        LocalDate endDate
) {
}
