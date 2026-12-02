package com.dhrms.recruitment_service.mapper;

import com.dhrms.recruitment_service.domain.Candidate;
import com.dhrms.recruitment_service.domain.OnboardingFile;
import com.dhrms.recruitment_service.dto.OnboardingDto;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
public class OnboardingMapper {

    public OnboardingDto toDto(OnboardingFile o) {
        Candidate c = o.getProposal().getApplication().getCandidate();
        String raw = o.getCompletedSteps();
        List<String> steps = (raw == null || raw.isBlank()) ? List.of() : Arrays.asList(raw.split(","));
        return new OnboardingDto(
                o.getId(),
                o.getProposal().getId(),
                o.getProposal().getApplication().getId(),
                c.getFirstName() + " " + c.getLastName(),
                o.getCreatedEmployeeId(),
                o.getCreatedDate(),
                o.getStatus(),
                steps);
    }
}