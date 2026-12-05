package com.hrms.employee.service;

import com.hrms.employee.dto.CreateEmployeeRequest;
import com.hrms.employee.dto.EmployeeResponse;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class EmployeeProvisioningService {

    private static final Logger log =
            LoggerFactory.getLogger(EmployeeProvisioningService.class);

    private final KeycloakAdminClient keycloakAdminClient;
    private final EmployeeService employeeService;

    public EmployeeProvisioningService(
            KeycloakAdminClient keycloakAdminClient,
            EmployeeService employeeService) {

        this.keycloakAdminClient = keycloakAdminClient;
        this.employeeService = employeeService;
    }

    public EmployeeResponse createEmployee(CreateEmployeeRequest request) {

        // 1. Validate before creating an external identity.
        employeeService.validateEmployeeCreation(request);

        // 2. Create the Keycloak identity and assign EMPLOYEE role.
        String keycloakId = keycloakAdminClient.createUser(
                request.email(),
                request.firstName(),
                request.lastName()
        );

        // 3. Save the employee. The transaction commits before this call returns.
        try {
            return employeeService.createEmployee(request, keycloakId);

        } catch (RuntimeException databaseException) {

            // 4. Compensate if saving or committing the employee failed.
            try {
                keycloakAdminClient.deleteUser(keycloakId);

            } catch (RuntimeException cleanupException) {
                databaseException.addSuppressed(cleanupException);

                log.error(
                        "Failed to clean up Keycloak user {} after employee creation failed",
                        keycloakId,
                        cleanupException
                );
            }

            throw databaseException;
        }
    }
    public List<EmployeeResponse> getHrAdminEmployees() {
        List<String> keycloakIds =
                keycloakAdminClient.getUserIdsByRealmRole("HR_ADMIN");
        return employeeService.getEmployeesByKeycloakIds(keycloakIds);
    }
}
