package com.hrms.payroll.service;

import tools.jackson.databind.JsonNode;
import com.hrms.payroll.dto.ApiDtos.EmployeeSnapshot;
import com.hrms.payroll.exception.EmployeeServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;

@Component
public class EmployeeServiceClient {
    private final RestClient restClient;

    public EmployeeServiceClient(RestClient.Builder builder,
                                 @Value("${integration.employee-service.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public EmployeeSnapshot getEmployee(Long employeeId) {
        if (employeeId == null || employeeId <= 0) throw new EmployeeServiceException("Invalid employee ID");
        return fetch("/api/employees/" + employeeId);
    }

    public EmployeeSnapshot getCurrentEmployee() {
        return fetch("/api/employees/me");
    }

    private EmployeeSnapshot fetch(String path) {
        String token = currentBearerToken();
        try {
            JsonNode response = restClient.get().uri(path)
                    .headers(headers -> headers.setBearerAuth(token))
                    .retrieve().body(JsonNode.class);
            if (response == null) throw new EmployeeServiceException("Employee Service returned an empty response");
            JsonNode employee = response.has("data") && response.get("data").isObject()
                    ? response.get("data") : response;
            JsonNode user = employee.path("user").isObject() ? employee.path("user") : employee;
            long id = firstLong(employee, user, "id", "employeeId", "employee_id", "userId", "utilisateurId");
            if (id <= 0) throw new EmployeeServiceException("Employee Service response does not contain an employee ID");
            String firstName = firstText(employee, user, "firstName", "prenom", "first_name");
            String lastName = firstText(employee, user, "lastName", "nom", "last_name");
            String fullName = (firstName + " " + lastName).trim();
            if (fullName.isBlank()) fullName = firstText(employee, user, "fullName", "name", "nomComplet");
            String department = nestedText(employee, "department", "name");
            if (department.isBlank()) department = firstText(employee, user, "departmentName", "departement");
            String position = nestedText(employee, "position", "name");
            if (position.isBlank()) position = firstText(employee, user, "positionTitle", "positionName", "poste");
            boolean active = firstBoolean(employee, user, false, "active", "actif", "enabled");
            return new EmployeeSnapshot(id,
                    firstText(employee, user, "matricule", "employeeNumber"),
                    firstName, lastName, fullName,
                    firstText(employee, user, "email", "courriel"),
                    department, position, active);
        } catch (RestClientResponseException ex) {
            throw new EmployeeServiceException("Employee Service returned HTTP " + ex.getStatusCode().value()
                    + " for " + path + ". Check Employee Service permissions and the forwarded Keycloak role.", ex);
        } catch (ResourceAccessException ex) {
            throw new EmployeeServiceException("Cannot connect to Employee Service at " + path, ex);
        }
    }

    private String currentBearerToken() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            return jwtAuthentication.getToken().getTokenValue();
        }
        throw new EmployeeServiceException("No Keycloak bearer token is available to forward to Employee Service");
    }

    private String firstText(JsonNode primary, JsonNode secondary, String... fields) {
        for (String field : fields) {
            JsonNode value = primary.path(field);
            if (!value.isMissingNode() && !value.isNull() && !value.asText().isBlank()) return value.asText();
            value = secondary.path(field);
            if (!value.isMissingNode() && !value.isNull() && !value.asText().isBlank()) return value.asText();
        }
        return "";
    }

    private long firstLong(JsonNode primary, JsonNode secondary, String... fields) {
        for (String field : fields) {
            JsonNode value = primary.path(field);
            if (value.canConvertToLong()) return value.asLong();
            value = secondary.path(field);
            if (value.canConvertToLong()) return value.asLong();
        }
        return 0L;
    }

    private boolean firstBoolean(JsonNode primary, JsonNode secondary, boolean defaultValue, String... fields) {
        for (String field : fields) {
            JsonNode value = primary.path(field);
            if (value.isBoolean()) return value.asBoolean();
            value = secondary.path(field);
            if (value.isBoolean()) return value.asBoolean();
        }
        return defaultValue;
    }

    private String nestedText(JsonNode root, String parent, String child) {
        JsonNode value = root.path(parent).path(child);
        return value.isMissingNode() || value.isNull() ? "" : value.asText("");
    }
}
