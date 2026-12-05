
package com.hrms.employee.dto;

import com.hrms.employee.entity.ContractType;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateContractRequest(

        @NotNull
        ContractType contractType,

        @NotNull
        LocalDate startDate,

        LocalDate endDate

) {
}
