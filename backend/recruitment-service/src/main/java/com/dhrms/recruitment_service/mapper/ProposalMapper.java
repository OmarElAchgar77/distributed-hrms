package com.dhrms.recruitment_service.mapper;

import com.dhrms.recruitment_service.domain.RecruitmentProposal;
import com.dhrms.recruitment_service.dto.ProposalDto;
import org.springframework.stereotype.Component;

@Component
public class ProposalMapper {

    public ProposalDto toDto(RecruitmentProposal p) {
        return new ProposalDto(p.getId(), p.getApplication().getId(), p.getProposedSalary(),
                p.getPlannedStartDate(), p.getSentDate(), p.getResponseDate(), p.getResponse());
    }
}