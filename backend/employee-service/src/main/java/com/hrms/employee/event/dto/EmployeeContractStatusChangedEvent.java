package com.hrms.employee.event.dto;

import com.hrms.employee.entity.ContractStatus;

public record EmployeeContractStatusChangedEvent(
        Long contractId,
        Long employeeId,
        ContractStatus previousStatus,
        ContractStatus newStatus
) {
}
