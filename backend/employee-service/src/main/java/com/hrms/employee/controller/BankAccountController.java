package com.hrms.employee.controller;

import com.hrms.employee.dto.BankAccountResponse;
import com.hrms.employee.dto.CreateBankAccountRequest;
import com.hrms.employee.dto.UpdateBankAccountRequest;
import com.hrms.employee.service.EmployeeService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/employees/{employeeId}/bank-account")
public class BankAccountController {

    private final EmployeeService employeeService;

    public BankAccountController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @PostMapping
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ResponseEntity<BankAccountResponse> createBankAccount(
            @PathVariable Long employeeId,
            @Valid @RequestBody CreateBankAccountRequest request) {

        BankAccountResponse response =
                employeeService.createBankAccount(employeeId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ResponseEntity<BankAccountResponse> getBankAccount(
            @PathVariable Long employeeId) {

        return ResponseEntity.ok(
                employeeService.getBankAccount(employeeId));
    }

    @PutMapping
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ResponseEntity<BankAccountResponse> updateBankAccount(
            @PathVariable Long employeeId,
            @Valid @RequestBody UpdateBankAccountRequest request) {

        return ResponseEntity.ok(
                employeeService.updateBankAccount(employeeId, request));
    }
}

