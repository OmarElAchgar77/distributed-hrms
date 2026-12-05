package com.hrms.employee.controller;

import com.hrms.employee.dto.ContractResponse;
import com.hrms.employee.dto.UpdateContractRequest;
import com.hrms.employee.dto.UpdateContractStatusRequest;
import com.hrms.employee.service.EmployeeService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/contracts")
public class ContractController {

    private final EmployeeService employeeService;

    public ContractController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    // Get a contract — HR_ADMIN only
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ResponseEntity<ContractResponse> getContractById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                employeeService.getContractById(id)
        );
    }

    // Update contract details — HR_ADMIN only
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ResponseEntity<ContractResponse> updateContract(
            @PathVariable Long id,
            @Valid @RequestBody UpdateContractRequest request) {

        return ResponseEntity.ok(
                employeeService.updateContract(id, request)
        );
    }

    // Update contract status — HR_ADMIN only
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ResponseEntity<ContractResponse> updateContractStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateContractStatusRequest request) {

        return ResponseEntity.ok(
                employeeService.updateContractStatus(id, request)
        );
    }
}
