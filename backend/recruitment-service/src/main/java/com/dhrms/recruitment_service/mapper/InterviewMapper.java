package com.dhrms.recruitment_service.mapper;

import com.dhrms.recruitment_service.domain.Candidate;
import com.dhrms.recruitment_service.domain.Interview;
import com.dhrms.recruitment_service.dto.InterviewResponse;
import org.springframework.stereotype.Component;

@Component
public class InterviewMapper {

    /** includeInternal = false pour le candidat : on masque evaluation et comments. */
    public InterviewResponse toResponse(Interview i, boolean includeInternal) {
        Candidate c = i.getApplication().getCandidate();
        return new InterviewResponse(
                i.getId(),
                i.getApplication().getId(),
                c.getFirstName() + " " + c.getLastName(),
                i.getApplication().getJobOffer().getTitle(),
                i.getInterviewerId(),
                i.getInterviewDate(),
                i.getInterviewTime(),
                i.getLocation(),
                i.getVideoLink(),
                i.getInstructions(),
                i.getResult(),
                includeInternal ? i.getEvaluation() : null,
                includeInternal ? i.getComments() : null);
    }
}