package com.dhrms.recruitment_service.service;

import com.dhrms.recruitment_service.domain.JobOffer;
import com.dhrms.recruitment_service.domain.OfferStatus;
import com.dhrms.recruitment_service.domain.Skill;
import com.dhrms.recruitment_service.dto.JobOfferRequest;
import com.dhrms.recruitment_service.dto.JobOfferResponse;
import com.dhrms.recruitment_service.dto.PageResponse;
import com.dhrms.recruitment_service.exception.BusinessRuleException;
import com.dhrms.recruitment_service.exception.ResourceNotFoundException;
import com.dhrms.recruitment_service.mapper.JobOfferMapper;
import com.dhrms.recruitment_service.repository.JobOfferRepository;
import com.dhrms.recruitment_service.repository.SkillRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.HashSet;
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
    private final SkillRepository skillRepository;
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
    public PageResponse<JobOfferResponse> findAll(OfferStatus status, Pageable pageable) {
        Page<JobOffer> page = (status == null)
                ? jobOfferRepository.findAll(pageable)
                : jobOfferRepository.findByStatus(status, pageable);
        return PageResponse.from(page.map(mapper::toResponse));
    }

    @Transactional(readOnly = true)
    public JobOfferResponse findById(Long id) {
        return mapper.toResponse(getOrThrow(id));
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
                && !offer.getDeadline().isAfter(java.time.LocalDate.now())) {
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
        offer.setSkills(resolveSkills(r.skills()));
    }

    // Retrouve chaque compétence par son libellé, ou la crée si elle n'existe pas
    private Set<Skill> resolveSkills(Set<String> labels) {
        Set<Skill> skills = new HashSet<>();
        if (labels == null) {
            return skills;
        }
        for (String raw : labels) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String label = raw.trim();
            Skill skill = skillRepository.findByLabel(label)
                    .orElseGet(() -> skillRepository.save(Skill.builder().label(label).build()));
            skills.add(skill);
        }
        return skills;
    }
}