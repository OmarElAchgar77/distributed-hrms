package com.dhrms.recruitment_service.service;

import com.dhrms.recruitment_service.domain.Application;
import com.dhrms.recruitment_service.domain.ApplicationStatus;
import com.dhrms.recruitment_service.domain.Candidate;
import com.dhrms.recruitment_service.domain.JobOffer;
import com.dhrms.recruitment_service.domain.OfferStatus;
import com.dhrms.recruitment_service.dto.ApplicationRequest;
import com.dhrms.recruitment_service.dto.ApplicationResponse;
import com.dhrms.recruitment_service.dto.PageResponse;
import com.dhrms.recruitment_service.exception.BusinessRuleException;
import com.dhrms.recruitment_service.exception.ForbiddenException;
import com.dhrms.recruitment_service.exception.ResourceNotFoundException;
import com.dhrms.recruitment_service.mapper.ApplicationMapper;
import com.dhrms.recruitment_service.repository.ApplicationRepository;
import com.dhrms.recruitment_service.repository.CandidateRepository;
import com.dhrms.recruitment_service.repository.JobOfferRepository;
import com.dhrms.recruitment_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.dhrms.recruitment_service.domain.ApplicationStatus.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApplicationService {

    // Machine à états : état actuel -> états suivants possibles
    private static final Map<ApplicationStatus, Set<ApplicationStatus>> ALLOWED = Map.of(
            SUBMITTED, EnumSet.of(UNDER_REVIEW, REJECTED),
            UNDER_REVIEW, EnumSet.of(SHORTLISTED, REJECTED),
            SHORTLISTED, EnumSet.of(INTERVIEW_SCHEDULED, REJECTED),
            INTERVIEW_SCHEDULED, EnumSet.of(INTERVIEW_COMPLETED, REJECTED),
            INTERVIEW_COMPLETED, EnumSet.of(ACCEPTED, REJECTED),
            ACCEPTED, EnumSet.of(OFFER_SENT, REJECTED),
            OFFER_SENT, EnumSet.of(OFFER_ACCEPTED, REJECTED),
            OFFER_ACCEPTED, EnumSet.noneOf(ApplicationStatus.class),
            REJECTED, EnumSet.noneOf(ApplicationStatus.class),
            WITHDRAWN, EnumSet.noneOf(ApplicationStatus.class));

    // Statuts que HR/Manager peuvent poser à la main via PATCH.
    // Les autres sont posés automatiquement par les workflows entretien / proposition.
    private static final Set<ApplicationStatus> MANUAL_TARGETS = EnumSet.of(UNDER_REVIEW, SHORTLISTED, REJECTED);

    // Statuts finaux : plus aucun changement possible
    private static final Set<ApplicationStatus> FINAL_STATUSES = EnumSet.of(REJECTED, WITHDRAWN, OFFER_ACCEPTED);

    private final ApplicationRepository applicationRepository;
    private final CandidateRepository candidateRepository;
    private final JobOfferRepository jobOfferRepository;
    private final ApplicationMapper mapper;

    @Transactional
    public ApplicationResponse submit(CurrentUser user, ApplicationRequest request) {
        Candidate candidate = candidateRepository.findByKeycloakId(user.id())
                .orElseThrow(() -> new BusinessRuleException("Create your candidate profile before applying"));
        JobOffer offer = jobOfferRepository.findById(request.jobOfferId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Job offer not found with id " + request.jobOfferId()));

        if (offer.getStatus() != OfferStatus.PUBLISHED) {
            throw new BusinessRuleException("This job offer is not open for applications");
        }
        if (offer.getDeadline() != null && offer.getDeadline().isBefore(LocalDate.now())) {
            throw new BusinessRuleException("The deadline for this job offer has passed");
        }
        if (candidate.getCvUrl() == null) {
            throw new BusinessRuleException("Upload your CV before applying");
        }
        if (applicationRepository.existsByCandidateIdAndJobOfferId(candidate.getId(), offer.getId())) {
            throw new BusinessRuleException("You have already applied to this job offer");
        }

        Application application = Application.builder()
                .candidate(candidate)
                .jobOffer(offer)
                .submittedAt(LocalDate.now())
                .status(SUBMITTED)
                .build();
        Application saved = applicationRepository.save(application);

        // Placeholder : en Phase 6, on publiera ici l'événement Kafka application.submitted
        log.info("[event-placeholder] application.submitted applicationId={} candidateId={} jobOfferId={}",
                saved.getId(), candidate.getId(), offer.getId());

        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> findMine(CurrentUser user) {
        return candidateRepository.findByKeycloakId(user.id())
                .map(c -> applicationRepository.findByCandidateIdOrderBySubmittedAtDesc(c.getId())
                        .stream().map(mapper::toResponse).toList())
                .orElse(List.of());
    }

    @Transactional(readOnly = true)
    public PageResponse<ApplicationResponse> findAll(CurrentUser user, ApplicationStatus status, Pageable pageable) {
        requireStaff(user);
        Page<Application> page = (status == null)
                ? applicationRepository.findAll(pageable)
                : applicationRepository.findByStatus(status, pageable);
        return PageResponse.from(page.map(mapper::toResponse));
    }

    @Transactional(readOnly = true)
    public ApplicationResponse findById(Long id, CurrentUser user) {
        Application application = getOrThrow(id);
        if (!user.isStaff() && !isOwner(application, user)) {
            throw new ForbiddenException("You are not allowed to access this application");
        }
        return mapper.toResponse(application);
    }

    @Transactional
    public ApplicationResponse changeStatus(Long id, CurrentUser user, ApplicationStatus newStatus) {
        requireStaff(user);
        if (!MANUAL_TARGETS.contains(newStatus)) {
            throw new BusinessRuleException("Status " + newStatus
                    + " is set automatically by the interview/proposal workflow");
        }
        return mapper.toResponse(applyTransition(getOrThrow(id), newStatus));
    }

    @Transactional
    public ApplicationResponse withdraw(Long id, CurrentUser user) {
        Application application = getOrThrow(id);
        if (!isOwner(application, user)) {
            throw new ForbiddenException("You can only withdraw your own applications");
        }
        if (FINAL_STATUSES.contains(application.getStatus())) {
            throw new BusinessRuleException(
                    "An application in status " + application.getStatus() + " cannot be withdrawn");
        }
        application.setStatus(WITHDRAWN);
        return mapper.toResponse(applicationRepository.save(application));
    }

    /** Décision finale après les entretiens : réservée à HR_ADMIN. */
    @Transactional
    public ApplicationResponse accept(Long id, CurrentUser user) {
        if (!user.isHrAdmin()) {
            throw new ForbiddenException("Only HR_ADMIN can accept a candidate");
        }
        return mapper.toResponse(applyTransition(getOrThrow(id), ACCEPTED));
    }

    /**
     * Point d'entrée unique pour changer un statut en respectant la machine à états.
     * Les services d'entretien et de proposition l'appellent aussi.
     */
    @Transactional
    public Application applyTransition(Application application, ApplicationStatus newStatus) {
        ApplicationStatus current = application.getStatus();
        if (!ALLOWED.get(current).contains(newStatus)) {
            throw new BusinessRuleException("Transition not allowed: " + current + " -> " + newStatus);
        }
        application.setStatus(newStatus);
        return applicationRepository.save(application);
    }

    // ---------- méthodes privées ----------

    private Application getOrThrow(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id " + id));
    }

    private boolean isOwner(Application application, CurrentUser user) {
        return application.getCandidate().getKeycloakId().equals(user.id());
    }

    private void requireStaff(CurrentUser user) {
        if (!user.isStaff()) {
            throw new ForbiddenException("Only HR or managers can perform this action");
        }
    }
}