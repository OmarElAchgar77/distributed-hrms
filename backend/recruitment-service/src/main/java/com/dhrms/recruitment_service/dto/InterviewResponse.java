package com.dhrms.recruitment_service.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record InterviewResponse(
        Long id,
        Long applicationId,
        String candidateName,
        String jobOfferTitle,
        Long interviewerId,
        LocalDate interviewDate,
        LocalTime interviewTime,
        String location,
        String videoLink,
        String instructions,
        String result,
        String evaluation,   // null pour le candidat
        String comments) {   // null pour le candidat
}