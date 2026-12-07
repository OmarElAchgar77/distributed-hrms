package com.hrms.employee.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.hrms.employee.dto.AssignDepartmentManagerRequest;

import com.hrms.employee.dto.CreateDepartmentRequest;
import com.hrms.employee.dto.DepartmentResponse;
import com.hrms.employee.dto.EmployeeResponse;
import com.hrms.employee.dto.UpdateDepartmentRequest;
import com.hrms.employee.service.EmployeeService;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import com.hrms.employee.dto.AssignEmployeeDepartmentRequest;
import com.hrms.employee.dto.DepartmentEmployeeResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    private final EmployeeService employeeService;

    public DepartmentController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @PostMapping
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ResponseEntity<DepartmentResponse> createDepartment(
            @Valid @RequestBody CreateDepartmentRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(employeeService.createDepartment(request));
    }

    @SecurityRequirements
    @GetMapping
    public ResponseEntity<List<DepartmentResponse>> getDepartments() {

        return ResponseEntity.ok(employeeService.getDepartments());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('HR_ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<DepartmentResponse> getDepartmentById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                employeeService.getDepartmentById(id)
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ResponseEntity<DepartmentResponse> updateDepartment(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDepartmentRequest request) {

        return ResponseEntity.ok(
                employeeService.updateDepartment(id, request)
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ResponseEntity<Void> deleteDepartment(@PathVariable Long id) {

        employeeService.deleteDepartment(id);

        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/manager")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ResponseEntity<DepartmentResponse> assignDepartmentManager(
            @PathVariable Long id,
            @Valid @RequestBody AssignDepartmentManagerRequest request) {

        DepartmentResponse response =
                employeeService.assignDepartmentManager(id, request);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/employees")
    @PreAuthorize("hasAnyRole('HR_ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<List<DepartmentEmployeeResponse>> getDepartmentEmployees(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        boolean hrAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_HR_ADMIN"));

        return ResponseEntity.ok(
                employeeService.getDepartmentEmployees(
                        id, jwt.getSubject(), hrAdmin)
        );
    }

    @PostMapping("/{id}/employees")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ResponseEntity<EmployeeResponse> assignEmployeeToDepartment(
            @PathVariable Long id,
            @Valid @RequestBody AssignEmployeeDepartmentRequest request) {

        if (!id.equals(request.departmentId())) {
            throw new IllegalArgumentException(
                    "Department ID in URL and request body must match"
            );
        }

        EmployeeResponse response =
                employeeService.assignEmployeeDepartment(request.employeeId(), request);

        return ResponseEntity.ok(response);
    }
}
