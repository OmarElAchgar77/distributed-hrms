package com.hrms.employee.dto;

import com.hrms.employee.entity.ContractStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateContractStatusRequest(
        @NotNull ContractStatus status
) {
}
