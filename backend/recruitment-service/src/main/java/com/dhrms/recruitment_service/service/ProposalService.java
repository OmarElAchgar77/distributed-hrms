package com.dhrms.recruitment_service.service;

import com.dhrms.recruitment_service.domain.Application;
import com.dhrms.recruitment_service.domain.ApplicationStatus;
import com.dhrms.recruitment_service.domain.ProposalResponse;
import com.dhrms.recruitment_service.domain.RecruitmentProposal;
import com.dhrms.recruitment_service.dto.ProposalDto;
import com.dhrms.recruitment_service.dto.ProposalRequest;
import com.dhrms.recruitment_service.dto.ProposalRespondRequest;
import com.dhrms.recruitment_service.exception.BusinessRuleException;
import com.dhrms.recruitment_service.exception.ForbiddenException;
import com.dhrms.recruitment_service.exception.ResourceNotFoundException;
import com.dhrms.recruitment_service.mapper.ProposalMapper;
import com.dhrms.recruitment_service.repository.ApplicationRepository;
import com.dhrms.recruitment_service.repository.RecruitmentProposalRepository;
import com.dhrms.recruitment_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProposalService {

    private final RecruitmentProposalRepository proposalRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationService applicationService;
    private final OnboardingService onboardingService;
    private final ProposalMapper mapper;

    @Transactional
    public ProposalDto send(Long applicationId, CurrentUser user, ProposalRequest request) {
        requireHr(user);
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Application not found with id " + applicationId));

        if (application.getStatus() != ApplicationStatus.ACCEPTED) {
            throw new BusinessRuleException(
                    "A proposal can only be sent for an ACCEPTED application (current: "
                            + application.getStatus() + ")");
        }
        if (proposalRepository.existsByApplicationId(applicationId)) {
            throw new BusinessRuleException("A proposal has already been sent for this application");
        }

        RecruitmentProposal saved = proposalRepository.save(RecruitmentProposal.builder()
                .application(application)
                .proposedSalary(request.proposedSalary())
                .plannedStartDate(request.plannedStartDate())
                .sentDate(LocalDate.now())
                .build());
        applicationService.applyTransition(application, ApplicationStatus.OFFER_SENT);

        // Placeholder : événement Kafka proposal.sent (Phase 6)
        log.info("[event-placeholder] proposal.sent proposalId={} applicationId={}",
                saved.getId(), applicationId);
        return mapper.toDto(saved);
    }

    @Transactional(readOnly = true)
    public ProposalDto findById(Long id, CurrentUser user) {
        RecruitmentProposal proposal = getOrThrow(id);
        assertOwnerOrHr(proposal, user);
        return mapper.toDto(proposal);
    }

    @Transactional(readOnly = true)
    public ProposalDto findByApplication(Long applicationId, CurrentUser user) {
        RecruitmentProposal proposal = proposalRepository.findByApplicationId(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No proposal for application " + applicationId));
        assertOwnerOrHr(proposal, user);
        return mapper.toDto(proposal);
    }

    @Transactional
    public ProposalDto respond(Long id, CurrentUser user, ProposalRespondRequest request) {
        RecruitmentProposal proposal = getOrThrow(id);
        Application application = proposal.getApplication();

        if (!isOwner(proposal, user)) {
            throw new ForbiddenException("You can only respond to your own proposal");
        }
        if (proposal.getResponse() != null) {
            throw new BusinessRuleException("You have already responded to this proposal");
        }
        if (application.getStatus() != ApplicationStatus.OFFER_SENT) {
            throw new BusinessRuleException(
                    "This proposal can no longer be answered (application is " + application.getStatus() + ")");
        }

        proposal.setResponse(request.response());
        proposal.setResponseDate(LocalDate.now());
        RecruitmentProposal saved = proposalRepository.save(proposal);

        if (request.response() == ProposalResponse.ACCEPTED) {
            applicationService.applyTransition(application, ApplicationStatus.OFFER_ACCEPTED);
            onboardingService.createForProposal(saved);
            // Placeholder : événement Kafka application.accepted, consommé par Employee Service (Phase 6)
            log.info("[event-placeholder] application.accepted applicationId={} candidateId={}",
                    application.getId(), application.getCandidate().getId());
        } else {
            applicationService.applyTransition(application, ApplicationStatus.REJECTED);
        }
        return mapper.toDto(saved);
    }

    // ---------- méthodes privées ----------

    private RecruitmentProposal getOrThrow(Long id) {
        return proposalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Proposal not found with id " + id));
    }

    private boolean isOwner(RecruitmentProposal p, CurrentUser user) {
        return p.getApplication().getCandidate().getKeycloakId().equals(user.id());
    }

    private void assertOwnerOrHr(RecruitmentProposal p, CurrentUser user) {
        if (!user.isHrAdmin() && !isOwner(p, user)) {
            throw new ForbiddenException("You are not allowed to access this proposal");
        }
    }

    private void requireHr(CurrentUser user) {
        if (!user.isHrAdmin()) {
            throw new ForbiddenException("Only HR_ADMIN can send proposals");
        }
    }
}