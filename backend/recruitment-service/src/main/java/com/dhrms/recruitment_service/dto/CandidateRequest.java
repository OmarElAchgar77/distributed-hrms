package com.dhrms.recruitment_service.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Set;

public record CandidateRequest(
        @NotBlank(message = "Last name is required") @Size(max = 100) String lastName,
        @NotBlank(message = "First name is required") @Size(max = 100) String firstName,
        @NotBlank(message = "Email is required") @Email(message = "Invalid email") @Size(max = 150) String email,
        @Size(max = 30) String phone,
        @Size(max = 200) String education,
        @Valid List<DegreeDto> degrees,
        @Valid List<WorkExperienceDto> workExperiences,
        Set<String> skills) {
}