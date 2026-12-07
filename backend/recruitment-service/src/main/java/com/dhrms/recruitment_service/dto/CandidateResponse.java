package com.dhrms.recruitment_service.dto;

import java.util.List;
import java.util.Set;

public record CandidateResponse(
        Long id,
        String lastName,
        String firstName,
        String email,
        String phone,
        String education,
        boolean hasCv,
        boolean hasCoverLetter,
        List<DegreeDto> degrees,
        List<WorkExperienceDto> workExperiences,
        Set<String> skills) {
}