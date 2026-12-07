package com.dhrms.recruitment_service.service;

import com.dhrms.recruitment_service.domain.Candidate;
import com.dhrms.recruitment_service.domain.Degree;
import com.dhrms.recruitment_service.domain.DocumentType;
import com.dhrms.recruitment_service.domain.WorkExperience;
import com.dhrms.recruitment_service.dto.CandidateRequest;
import com.dhrms.recruitment_service.dto.CandidateResponse;
import com.dhrms.recruitment_service.dto.PageResponse;
import com.dhrms.recruitment_service.exception.BadRequestException;
import com.dhrms.recruitment_service.exception.BusinessRuleException;
import com.dhrms.recruitment_service.exception.ForbiddenException;
import com.dhrms.recruitment_service.exception.ResourceNotFoundException;
import com.dhrms.recruitment_service.mapper.CandidateMapper;
import com.dhrms.recruitment_service.repository.CandidateRepository;
import com.dhrms.recruitment_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class CandidateService {

    private static final String DOCX_TYPE =
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

    private final CandidateRepository candidateRepository;
    private final SkillService skillService;
    private final FileStorageService fileStorage;
    private final CandidateMapper mapper;

    public record DocumentDownload(Resource resource, String fileName, MediaType mediaType) {
    }

    @Transactional
    public CandidateResponse create(CurrentUser user, CandidateRequest request) {
        if (candidateRepository.existsByKeycloakId(user.id())) {
            throw new BusinessRuleException("A candidate profile already exists for this user");
        }
        Candidate candidate = Candidate.builder().keycloakId(user.id()).build();
        applyRequest(candidate, request);
        return mapper.toResponse(candidateRepository.save(candidate));
    }

    @Transactional(readOnly = true)
    public CandidateResponse getMe(CurrentUser user) {
        Candidate candidate = candidateRepository.findByKeycloakId(user.id())
                .orElseThrow(() -> new ResourceNotFoundException("No candidate profile for the current user"));
        return mapper.toResponse(candidate);
    }

    @Transactional(readOnly = true)
    public PageResponse<CandidateResponse> findAll(CurrentUser user, Pageable pageable) {
        requireStaff(user);
        return PageResponse.from(candidateRepository.findAll(pageable).map(mapper::toResponse));
    }

    @Transactional(readOnly = true)
    public CandidateResponse findById(Long id, CurrentUser user) {
        Candidate candidate = getOrThrow(id);
        assertOwnerOrStaff(candidate, user);
        return mapper.toResponse(candidate);
    }

    @Transactional
    public CandidateResponse update(Long id, CurrentUser user, CandidateRequest request) {
        Candidate candidate = getOrThrow(id);
        if (!user.isHrAdmin() && !isOwner(candidate, user)) {
            throw new ForbiddenException("You can only modify your own profile");
        }
        applyRequest(candidate, request);
        return mapper.toResponse(candidateRepository.save(candidate));
    }

    @Transactional
    public CandidateResponse uploadDocument(Long id, CurrentUser user, DocumentType type, MultipartFile file) {
        Candidate candidate = getOrThrow(id);
        if (!isOwner(candidate, user)) {
            throw new ForbiddenException("You can only upload documents to your own profile");
        }
        String storedName = fileStorage.store(file);
        String previous;
        if (type == DocumentType.CV) {
            previous = candidate.getCvUrl();
            candidate.setCvUrl(storedName);
        } else {
            previous = candidate.getCoverLetterUrl();
            candidate.setCoverLetterUrl(storedName);
        }
        Candidate saved = candidateRepository.save(candidate);
        fileStorage.deleteQuietly(previous);
        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public DocumentDownload downloadDocument(Long id, CurrentUser user, DocumentType type) {
        Candidate candidate = getOrThrow(id);
        assertOwnerOrStaff(candidate, user);
        String storedName = (type == DocumentType.CV) ? candidate.getCvUrl() : candidate.getCoverLetterUrl();
        if (storedName == null) {
            throw new ResourceNotFoundException("No " + type + " uploaded for this candidate");
        }
        MediaType mediaType = storedName.endsWith(".pdf")
                ? MediaType.APPLICATION_PDF
                : MediaType.parseMediaType(DOCX_TYPE);
        return new DocumentDownload(fileStorage.load(storedName), storedName, mediaType);
    }

    // ---------- méthodes privées ----------

    private Candidate getOrThrow(Long id) {
        return candidateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with id " + id));
    }

    private boolean isOwner(Candidate candidate, CurrentUser user) {
        return candidate.getKeycloakId().equals(user.id());
    }

    private void assertOwnerOrStaff(Candidate candidate, CurrentUser user) {
        if (!user.isStaff() && !isOwner(candidate, user)) {
            throw new ForbiddenException("You are not allowed to access this candidate");
        }
    }

    private void requireStaff(CurrentUser user) {
        if (!user.isStaff()) {
            throw new ForbiddenException("Only HR or managers can list candidates");
        }
    }

    private void applyRequest(Candidate c, CandidateRequest r) {
        c.setLastName(r.lastName());
        c.setFirstName(r.firstName());
        c.setEmail(r.email());
        c.setPhone(r.phone());
        c.setEducation(r.education());

        // On vide puis on remplit la MÊME collection (obligatoire avec orphanRemoval)
        c.getDegrees().clear();
        if (r.degrees() != null) {
            r.degrees().forEach(d -> c.getDegrees().add(Degree.builder()
                    .candidate(c)
                    .title(d.title())
                    .institution(d.institution())
                    .graduationYear(d.graduationYear())
                    .build()));
        }

        c.getWorkExperiences().clear();
        if (r.workExperiences() != null) {
            r.workExperiences().forEach(w -> {
                if (w.startDate() != null && w.endDate() != null && w.endDate().isBefore(w.startDate())) {
                    throw new BadRequestException(
                            "End date must not be before start date for experience '" + w.jobTitle() + "'");
                }
                c.getWorkExperiences().add(WorkExperience.builder()
                        .candidate(c)
                        .jobTitle(w.jobTitle())
                        .company(w.company())
                        .startDate(w.startDate())
                        .endDate(w.endDate())
                        .description(w.description())
                        .build());
            });
        }

        c.setSkills(skillService.resolve(r.skills()));
    }
}