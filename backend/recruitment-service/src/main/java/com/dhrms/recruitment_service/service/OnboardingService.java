package com.dhrms.recruitment_service.service;

import com.dhrms.recruitment_service.domain.OnboardingFile;
import com.dhrms.recruitment_service.domain.OnboardingStatus;
import com.dhrms.recruitment_service.domain.ProposalResponse;
import com.dhrms.recruitment_service.domain.RecruitmentProposal;
import com.dhrms.recruitment_service.dto.OnboardingDto;
import com.dhrms.recruitment_service.dto.OnboardingRequest;
import com.dhrms.recruitment_service.exception.BusinessRuleException;
import com.dhrms.recruitment_service.exception.ForbiddenException;
import com.dhrms.recruitment_service.exception.ResourceNotFoundException;
import com.dhrms.recruitment_service.mapper.OnboardingMapper;
import com.dhrms.recruitment_service.repository.OnboardingFileRepository;
import com.dhrms.recruitment_service.repository.RecruitmentProposalRepository;
import com.dhrms.recruitment_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OnboardingService {

    private final OnboardingFileRepository onboardingRepository;
    private final RecruitmentProposalRepository proposalRepository;
    private final OnboardingMapper mapper;

    /** Appelé automatiquement quand le candidat accepte la proposition. */
    @Transactional
    public OnboardingFile createForProposal(RecruitmentProposal proposal) {
        if (onboardingRepository.existsByProposalId(proposal.getId())) {
            throw new BusinessRuleException("An onboarding file already exists for this proposal");
        }
        return onboardingRepository.save(OnboardingFile.builder()
                .proposal(proposal)
                .createdDate(LocalDate.now())
                .status(OnboardingStatus.IN_PROGRESS)
                .build());
    }

    /** Création manuelle (contrat d'API) : utile si la création automatique a échoué. */
    @Transactional
    public OnboardingDto create(CurrentUser user, OnboardingRequest request) {
        requireHr(user);
        RecruitmentProposal proposal = proposalRepository.findById(request.proposalId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Proposal not found with id " + request.proposalId()));
        if (proposal.getResponse() != ProposalResponse.ACCEPTED) {
            throw new BusinessRuleException("The proposal must be accepted by the candidate first");
        }
        return mapper.toDto(createForProposal(proposal));
    }

    @Transactional(readOnly = true)
    public OnboardingDto findById(Long id, CurrentUser user) {
        requireHr(user);
        return mapper.toDto(getOrThrow(id));
    }

    @Transactional
    public OnboardingDto updateStatus(Long id, CurrentUser user, OnboardingStatus newStatus) {
        requireHr(user);
        OnboardingFile file = getOrThrow(id);
        assertInProgress(file);
        if (newStatus == OnboardingStatus.IN_PROGRESS) {
            throw new BusinessRuleException("Choose COMPLETED or CANCELLED");
        }
        file.setStatus(newStatus);
        return mapper.toDto(onboardingRepository.save(file));
    }

    @Transactional
    public OnboardingDto updateSteps(Long id, CurrentUser user, List<String> steps) {
        requireHr(user);
        OnboardingFile file = getOrThrow(id);
        assertInProgress(file);
        // dédoublonne en gardant l'ordre ; stocké en texte séparé par des virgules
        file.setCompletedSteps(String.join(",", new LinkedHashSet<>(steps)));
        return mapper.toDto(onboardingRepository.save(file));
    }

    private OnboardingFile getOrThrow(Long id) {
        return onboardingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Onboarding file not found with id " + id));
    }

    private void assertInProgress(OnboardingFile file) {
        if (file.getStatus() != OnboardingStatus.IN_PROGRESS) {
            throw new BusinessRuleException("Onboarding is already " + file.getStatus());
        }
    }

    private void requireHr(CurrentUser user) {
        if (!user.isHrAdmin()) {
            throw new ForbiddenException("Only HR_ADMIN can manage onboarding");
        }
    }
}