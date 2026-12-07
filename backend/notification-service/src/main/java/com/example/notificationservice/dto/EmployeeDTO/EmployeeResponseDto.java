package com.example.notificationservice.dto.EmployeeDTO;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EmployeeResponseDto(
        Long id,

        @NotBlank
        String firstName,

        @NotBlank
        String lastName,

        @Email
        String email,

        Long managerId


) {
}