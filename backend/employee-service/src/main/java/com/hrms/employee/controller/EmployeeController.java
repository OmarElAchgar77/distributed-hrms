package com.hrms.employee.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;

import java.util.List;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import com.hrms.employee.dto.EmployeeDocumentResponse;

import com.hrms.employee.dto.ContractResponse;
import com.hrms.employee.dto.CreateContractRequest;
import com.hrms.employee.dto.CreateEmployeeRequest;
import com.hrms.employee.dto.EmployeeResponse;
import com.hrms.employee.dto.UpdateEmployeeRequest;
import com.hrms.employee.dto.UpdateEmployeeStatusRequest;
import com.hrms.employee.service.EmployeeService;
import com.hrms.employee.service.EmployeeProvisioningService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final EmployeeProvisioningService employeeProvisioningService;

    public EmployeeController(
            EmployeeService employeeService,
            EmployeeProvisioningService employeeProvisioningService) {

        this.employeeService = employeeService;
        this.employeeProvisioningService = employeeProvisioningService;
    }

    // Public health check
    @SecurityRequirements
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
            "service", "employee-service",
            "status", "UP"
        );
    }

    // Create an employee — HR_ADMIN only
    @PostMapping
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ResponseEntity<EmployeeResponse> createEmployee(
            @Valid @RequestBody CreateEmployeeRequest request) {

        EmployeeResponse response =
                employeeProvisioningService.createEmployee(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Get the authenticated employee's own profile
    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('HR_ADMIN', 'MANAGER', 'EMPLOYEE', 'SERVICE')")
    public ResponseEntity<EmployeeResponse> getMyProfile(
            @AuthenticationPrincipal Jwt jwt) {

        String keycloakId = jwt.getSubject();

        EmployeeResponse response =
                employeeService.getMyProfile(keycloakId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/hr-admins")
    @PreAuthorize("hasAnyRole('HR_ADMIN', 'MANAGER', 'SERVICE')")
    public ResponseEntity<List<EmployeeResponse>> getHrAdminEmployees() {
        return ResponseEntity.ok(
                employeeProvisioningService.getHrAdminEmployees());
    }

    // Numeric Employee Service ID lookup
    @GetMapping("/{id:\\d+}")
    @PreAuthorize("hasAnyRole('HR_ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<EmployeeResponse> getEmployeeById(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        boolean hrAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_HR_ADMIN"));

        boolean manager = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MANAGER"));

        EmployeeResponse response = employeeService.getEmployeeById(
                id, jwt.getSubject(), hrAdmin, manager);

        return ResponseEntity.ok(response);
    }

    // Keycloak user ID lookup. UUID pattern avoids conflict with numeric IDs.
    @GetMapping("/{keycloakId:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}}")
    @PreAuthorize("hasAnyRole('HR_ADMIN', 'MANAGER', 'EMPLOYEE'), 'SERVICE'")
    public ResponseEntity<EmployeeResponse> getEmployeeByKeycloakId(
            @PathVariable String keycloakId,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        boolean hrAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_HR_ADMIN"));
        boolean manager = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MANAGER"));

        return ResponseEntity.ok(employeeService.getEmployeeByKeycloakId(
                keycloakId, jwt.getSubject(), hrAdmin, manager));
    }

    // Get all employees with search,
    @GetMapping
    @PreAuthorize("hasAnyRole('HR_ADMIN', 'MANAGER')")
    public ResponseEntity<Page<EmployeeResponse>> getAllEmployees(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long positionId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative");
        }

        if (size < 1 || size > 50) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 50");
        }

        boolean hrAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_HR_ADMIN"));

        Long managerId = null;

        if (!hrAdmin) {
            managerId = employeeService.getMyEmployeeId(jwt.getSubject());
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.ASC, "id")
        );

        Page<EmployeeResponse> response = employeeService.getAllEmployees(
                search,
                departmentId,
                positionId,
                active,
                pageable,
                managerId
        );

        return ResponseEntity.ok(response);
    }

    // Get an employee's manager
    @GetMapping("/{id}/manager")
    @PreAuthorize("hasAnyRole('HR_ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<EmployeeResponse> getEmployeeManager(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        boolean hrAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_HR_ADMIN"));

        boolean manager = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MANAGER"));

        EmployeeResponse response = employeeService.getEmployeeManager(
                id, jwt.getSubject(), hrAdmin, manager);

        return ResponseEntity.ok(response);
    }

    // Update an employee — HR_ADMIN only
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('HR_ADMIN'), 'SERVICE'")
    public ResponseEntity<EmployeeResponse> updateEmployee(
            @PathVariable Long id,
            @Valid @RequestBody UpdateEmployeeRequest request) {

        EmployeeResponse response =
                employeeService.updateEmployee(id, request);

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ResponseEntity<EmployeeResponse> updateEmployeeStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateEmployeeStatusRequest request) {

        EmployeeResponse response =
                employeeService.updateEmployeeStatus(id, request);

        return ResponseEntity.ok(response);
    }


    // Create a contract for an employee — HR_ADMIN only
    @PostMapping("/{employeeId}/contracts")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ResponseEntity<ContractResponse> createContract(
            @PathVariable Long employeeId,
            @Valid @RequestBody CreateContractRequest request) {

        ContractResponse response =
                employeeService.createContract(employeeId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/{employeeId}/contracts")
    @PreAuthorize("hasAnyRole('HR_ADMIN', 'EMPLOYEE')")
    public ResponseEntity<List<ContractResponse>> getEmployeeContracts(
            @PathVariable Long employeeId,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        boolean hrAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_HR_ADMIN"));

        return ResponseEntity.ok(
                employeeService.getEmployeeContracts(
                        employeeId, jwt.getSubject(), hrAdmin)
        );
    }

    @PostMapping(
            value = "/{employeeId}/documents",
            consumes = "multipart/form-data"
    )
    @PreAuthorize("hasAnyRole('HR_ADMIN', 'EMPLOYEE')")
    public ResponseEntity<EmployeeDocumentResponse> uploadEmployeeDocument(
            @PathVariable Long employeeId,
            @RequestParam("documentType") String documentType,
            @RequestPart("file") MultipartFile file,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        boolean hrAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_HR_ADMIN"));

        EmployeeDocumentResponse response =
                employeeService.uploadEmployeeDocument(
                        employeeId,
                        documentType,
                        file,
                        jwt.getSubject(),
                        hrAdmin
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{employeeId}/documents")
    @PreAuthorize("hasAnyRole('HR_ADMIN', 'EMPLOYEE')")
    public ResponseEntity<List<EmployeeDocumentResponse>> getEmployeeDocuments(
            @PathVariable Long employeeId,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        boolean hrAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_HR_ADMIN"));

        return ResponseEntity.ok(
                employeeService.getEmployeeDocuments(
                        employeeId,
                        jwt.getSubject(),
                        hrAdmin
                )
        );
    }

    @GetMapping("/{id}/team")
    @PreAuthorize("hasAnyRole('HR_ADMIN', 'MANAGER', 'SERVICE')")
    public ResponseEntity<List<EmployeeResponse>> getEmployeeTeam(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        boolean hrAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_HR_ADMIN"));

        return ResponseEntity.ok(
                employeeService.getEmployeeTeam(
                        id, jwt.getSubject(), hrAdmin)
        );
    }

}