package com.hrms.employee.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.hrms.employee.dto.CreatePositionRequest;
import com.hrms.employee.dto.PositionResponse;
import com.hrms.employee.dto.UpdatePositionRequest;
import com.hrms.employee.service.EmployeeService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/positions")
public class PositionController {

    private final EmployeeService employeeService;

    public PositionController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @PostMapping
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ResponseEntity<PositionResponse> createPosition(
            @Valid @RequestBody CreatePositionRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(employeeService.createPosition(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('HR_ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<List<PositionResponse>> getPositions() {

        return ResponseEntity.ok(employeeService.getPositions());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('HR_ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<PositionResponse> getPositionById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                employeeService.getPositionById(id)
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ResponseEntity<PositionResponse> updatePosition(
            @PathVariable Long id,
            @Valid @RequestBody UpdatePositionRequest request) {

        return ResponseEntity.ok(
                employeeService.updatePosition(id, request)
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ResponseEntity<Void> deletePosition(@PathVariable Long id) {

        employeeService.deletePosition(id);

        return ResponseEntity.noContent().build();
    }
}
