package com.dhrms.recruitment_service.mapper;

import com.dhrms.recruitment_service.domain.JobOffer;
import com.dhrms.recruitment_service.domain.Skill;
import com.dhrms.recruitment_service.dto.JobOfferResponse;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

@Component
public class JobOfferMapper {

    public JobOfferResponse toResponse(JobOffer offer) {
        Set<String> skillLabels = offer.getSkills().stream()
                .map(Skill::getLabel)
                .collect(Collectors.toSet());

        return new JobOfferResponse(
                offer.getId(),
                offer.getTitle(),
                offer.getDescription(),
                offer.getCategory(),
                offer.getEducationLevel(),
                offer.getRequiredExperience(),
                offer.getDuration(),
                offer.getNumberOfPositions(),
                offer.getDeadline(),
                offer.getStatus(),
                offer.getCreatedById(),
                offer.getManagerId(),
                skillLabels,
                offer.getCreatedAt());
    }
}