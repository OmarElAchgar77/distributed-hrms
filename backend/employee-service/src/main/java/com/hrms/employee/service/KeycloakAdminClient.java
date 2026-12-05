package com.hrms.employee.service;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.hrms.employee.config.KeycloakAdminProperties;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

@Component
public class KeycloakAdminClient {

    private final RestClient restClient;
    private final KeycloakAdminProperties properties;

    public KeycloakAdminClient(KeycloakAdminProperties properties) {

        this.restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .build();

        this.properties = properties;
    }

    public String createUser(
            String email,
            String firstName,
            String lastName) {

        String accessToken = getAdminAccessToken();

        Map<String, Object> user = new LinkedHashMap<>();
        user.put("username", email);
        user.put("email", email);
        user.put("firstName", firstName);
        user.put("lastName", lastName);
        user.put("enabled", true);
        user.put("emailVerified", false);

        var response = restClient.post()
                .uri("/admin/realms/{realm}/users", properties.realm())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(user)
                .retrieve()
                .toBodilessEntity();

        URI location = response.getHeaders().getLocation();

        if (location == null || location.getPath() == null) {
            throw new IllegalStateException(
                    "Keycloak created the user but returned no user location");
        }

        String path = location.getPath();
        String userId = path.substring(path.lastIndexOf('/') + 1);

        if (userId.isBlank()) {
            throw new IllegalStateException(
                    "Keycloak returned an invalid user location");
        }

        try {
            assignEmployeeRole(userId, accessToken);
        } catch (RuntimeException exception) {
            try {
                deleteUser(userId);
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }

        return userId;
    }

    public void deleteUser(String userId) {

        String accessToken = getAdminAccessToken();

        restClient.delete()
                .uri("/admin/realms/{realm}/users/{userId}",
                        properties.realm(), userId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .retrieve()
                .toBodilessEntity();
    }

    private void assignEmployeeRole(String userId, String accessToken) {

        RealmRole role = restClient.get()
                .uri("/admin/realms/{realm}/roles/{roleName}",
                        properties.realm(), "EMPLOYEE")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .retrieve()
                .body(RealmRole.class);

        if (role == null || role.id() == null || role.name() == null) {
            throw new IllegalStateException(
                    "EMPLOYEE realm role was not found in Keycloak");
        }

        restClient.post()
                .uri("/admin/realms/{realm}/users/{userId}/role-mappings/realm",
                        properties.realm(), userId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(List.of(role))
                .retrieve()
                .toBodilessEntity();
    }

    private String getAdminAccessToken() {

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", properties.clientId());
        form.add("client_secret", properties.clientSecret());

        TokenResponse token = restClient.post()
                .uri("/realms/{realm}/protocol/openid-connect/token",
                        properties.realm())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(TokenResponse.class);

        if (token == null || token.accessToken() == null
                || token.accessToken().isBlank()) {
            throw new IllegalStateException(
                    "Keycloak did not return an access token");
        }

        return token.accessToken();
    }

    private record TokenResponse(
            @JsonProperty("access_token") String accessToken) {
    }

    private record RealmRole(String id, String name) {
    }
}
