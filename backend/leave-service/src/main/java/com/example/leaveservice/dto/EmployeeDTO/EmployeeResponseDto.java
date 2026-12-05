package com.example.leaveservice.dto.EmployeeDTO;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record EmployeeResponseDto(
        Long id,

        @NotBlank
        String firstName,

        @NotBlank
        String lastName,

        @Email
        String email


) {
}