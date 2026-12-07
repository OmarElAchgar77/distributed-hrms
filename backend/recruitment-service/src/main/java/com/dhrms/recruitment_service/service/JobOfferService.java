package com.dhrms.recruitment_service.service;

import com.dhrms.recruitment_service.domain.JobOffer;
import com.dhrms.recruitment_service.domain.OfferStatus;
import com.dhrms.recruitment_service.dto.JobOfferRequest;
import com.dhrms.recruitment_service.dto.JobOfferResponse;
import com.dhrms.recruitment_service.dto.PageResponse;
import com.dhrms.recruitment_service.exception.BusinessRuleException;
import com.dhrms.recruitment_service.exception.ResourceNotFoundException;
import com.dhrms.recruitment_service.mapper.JobOfferMapper;
import com.dhrms.recruitment_service.repository.JobOfferRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class JobOfferService {

    // Transitions autorisées : état actuel -> états possibles
    private static final Map<OfferStatus, Set<OfferStatus>> ALLOWED_TRANSITIONS = Map.of(
            OfferStatus.DRAFT, EnumSet.of(OfferStatus.PUBLISHED),
            OfferStatus.PUBLISHED, EnumSet.of(OfferStatus.CLOSED),
            OfferStatus.CLOSED, EnumSet.of(OfferStatus.ARCHIVED),
            OfferStatus.ARCHIVED, EnumSet.noneOf(OfferStatus.class));

    private final JobOfferRepository jobOfferRepository;
    private final SkillService skillService;
    private final JobOfferMapper mapper;

    @Transactional
    public JobOfferResponse create(JobOfferRequest request) {
        JobOffer offer = JobOffer.builder()
                .status(OfferStatus.DRAFT)
                .build();
        applyRequest(offer, request);
        return mapper.toResponse(jobOfferRepository.save(offer));
    }

       @Transactional(readOnly = true)
    public PageResponse<JobOfferResponse> findAll(OfferStatus status, Pageable pageable, boolean staff) {
        // Le public (et les candidats) ne voient que les offres publiées
        OfferStatus effective = staff ? status : OfferStatus.PUBLISHED;
        Page<JobOffer> page = (effective == null)
                ? jobOfferRepository.findAll(pageable)
                : jobOfferRepository.findByStatus(effective, pageable);
        return PageResponse.from(page.map(mapper::toResponse));
    }

    @Transactional(readOnly = true)
    public JobOfferResponse findById(Long id, boolean staff) {
        JobOffer offer = getOrThrow(id);
        if (!staff && offer.getStatus() != OfferStatus.PUBLISHED) {
            // 404 plutôt que 403 : on ne révèle pas l'existence d'un brouillon
            throw new ResourceNotFoundException("Job offer not found with id " + id);
        }
        return mapper.toResponse(offer);
    }

    @Transactional
    public JobOfferResponse update(Long id, JobOfferRequest request) {
        JobOffer offer = getOrThrow(id);
        if (offer.getStatus() == OfferStatus.CLOSED || offer.getStatus() == OfferStatus.ARCHIVED) {
            throw new BusinessRuleException(
                    "A " + offer.getStatus() + " job offer can no longer be modified");
        }
        applyRequest(offer, request);
        return mapper.toResponse(jobOfferRepository.save(offer));
    }

    @Transactional
    public JobOfferResponse changeStatus(Long id, OfferStatus newStatus) {
        JobOffer offer = getOrThrow(id);
        OfferStatus current = offer.getStatus();

        if (!ALLOWED_TRANSITIONS.get(current).contains(newStatus)) {
            throw new BusinessRuleException(
                    "Transition not allowed: " + current + " -> " + newStatus);
        }
        if (newStatus == OfferStatus.PUBLISHED
                && offer.getDeadline() != null
                && !offer.getDeadline().isAfter(LocalDate.now())) {
            throw new BusinessRuleException("Cannot publish an offer whose deadline has passed");
        }
        offer.setStatus(newStatus);
        return mapper.toResponse(jobOfferRepository.save(offer));
    }

    @Transactional
    public void delete(Long id) {
        JobOffer offer = getOrThrow(id);
        if (offer.getStatus() != OfferStatus.DRAFT) {
            throw new BusinessRuleException("Only DRAFT job offers can be deleted");
        }
        jobOfferRepository.delete(offer);
    }

    // ---------- méthodes privées ----------

    private JobOffer getOrThrow(Long id) {
        return jobOfferRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job offer not found with id " + id));
    }

    private void applyRequest(JobOffer offer, JobOfferRequest r) {
        offer.setTitle(r.title());
        offer.setDescription(r.description());
        offer.setCategory(r.category());
        offer.setEducationLevel(r.educationLevel());
        offer.setRequiredExperience(r.requiredExperience());
        offer.setDuration(r.duration());
        offer.setNumberOfPositions(r.numberOfPositions());
        offer.setDeadline(r.deadline());
        offer.setCreatedById(r.createdById());
        offer.setManagerId(r.managerId());
        offer.setSkills(skillService.resolve(r.skills()));
    }
}