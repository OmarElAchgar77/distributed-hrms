package com.dhrms.recruitment_service.mapper;

import com.dhrms.recruitment_service.domain.Application;
import com.dhrms.recruitment_service.dto.ApplicationResponse;
import org.springframework.stereotype.Component;

@Component
public class ApplicationMapper {

    public ApplicationResponse toResponse(Application a) {
        return new ApplicationResponse(
                a.getId(),
                a.getCandidate().getId(),
                a.getCandidate().getFirstName() + " " + a.getCandidate().getLastName(),
                a.getJobOffer().getId(),
                a.getJobOffer().getTitle(),
                a.getSubmittedAt(),
                a.getStatus());
    }
}