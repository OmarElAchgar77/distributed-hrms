package com.dhrms.recruitment_service.service;

import com.dhrms.recruitment_service.domain.Application;
import com.dhrms.recruitment_service.domain.ApplicationStatus;
import com.dhrms.recruitment_service.domain.Interview;
import com.dhrms.recruitment_service.domain.InterviewResult;
import com.dhrms.recruitment_service.dto.InterviewRequest;
import com.dhrms.recruitment_service.dto.InterviewResponse;
import com.dhrms.recruitment_service.dto.InterviewResultRequest;
import com.dhrms.recruitment_service.dto.PageResponse;
import com.dhrms.recruitment_service.exception.BadRequestException;
import com.dhrms.recruitment_service.exception.BusinessRuleException;
import com.dhrms.recruitment_service.exception.ForbiddenException;
import com.dhrms.recruitment_service.exception.ResourceNotFoundException;
import com.dhrms.recruitment_service.mapper.InterviewMapper;
import com.dhrms.recruitment_service.repository.ApplicationRepository;
import com.dhrms.recruitment_service.repository.InterviewRepository;
import com.dhrms.recruitment_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class InterviewService {

    private final InterviewRepository interviewRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationService applicationService;
    private final InterviewMapper mapper;

    @Transactional
    public InterviewResponse schedule(Long applicationId, CurrentUser user, InterviewRequest request) {
        requireStaff(user);
        validateLocation(request);
        Application application = getApplication(applicationId);

        ApplicationStatus status = application.getStatus();
        if (status == ApplicationStatus.SHORTLISTED) {
            applicationService.applyTransition(application, ApplicationStatus.INTERVIEW_SCHEDULED);
        } else if (status == ApplicationStatus.INTERVIEW_SCHEDULED) {
            // Nouvel entretien possible seulement si tous les précédents ont un résultat
            if (interviewRepository.existsByApplicationIdAndResultIsNull(applicationId)) {
                throw new BusinessRuleException("An interview is already pending for this application");
            }
        } else {
            throw new BusinessRuleException(
                    "An interview can only be scheduled for a SHORTLISTED application (current: " + status + ")");
        }

        Interview interview = Interview.builder().application(application).build();
        apply(interview, request);
        Interview saved = interviewRepository.save(interview);

        // Placeholder : événement Kafka interview.scheduled (Phase 6)
        log.info("[event-placeholder] interview.scheduled interviewId={} applicationId={}",
                saved.getId(), applicationId);
        return mapper.toResponse(saved, true);
    }

    @Transactional(readOnly = true)
    public PageResponse<InterviewResponse> findAll(CurrentUser user, Pageable pageable) {
        requireStaff(user);
        return PageResponse.from(interviewRepository.findAll(pageable).map(i -> mapper.toResponse(i, true)));
    }

    @Transactional(readOnly = true)
    public InterviewResponse findById(Long id, CurrentUser user) {
        Interview interview = getOrThrow(id);
        assertOwnerOrStaff(interview.getApplication(), user);
        return mapper.toResponse(interview, user.isStaff());
    }

    @Transactional(readOnly = true)
    public List<InterviewResponse> findByApplication(Long applicationId, CurrentUser user) {
        Application application = getApplication(applicationId);
        assertOwnerOrStaff(application, user);
        boolean internal = user.isStaff();
        return interviewRepository.findByApplicationIdOrderByInterviewDateAscInterviewTimeAsc(applicationId)
                .stream().map(i -> mapper.toResponse(i, internal)).toList();
    }

    @Transactional
    public InterviewResponse update(Long id, CurrentUser user, InterviewRequest request) {
        requireStaff(user);
        validateLocation(request);
        Interview interview = getOrThrow(id);
        if (interview.getResult() != null) {
            throw new BusinessRuleException("An interview with a recorded result cannot be modified");
        }
        apply(interview, request);
        return mapper.toResponse(interviewRepository.save(interview), true);
    }

    @Transactional
    public InterviewResponse recordResult(Long id, CurrentUser user, InterviewResultRequest request) {
        requireStaff(user);
        Interview interview = getOrThrow(id);
        if (interview.getResult() != null) {
            throw new BusinessRuleException("A result has already been recorded for this interview");
        }
        Application application = interview.getApplication();
        if (application.getStatus() != ApplicationStatus.INTERVIEW_SCHEDULED) {
            throw new BusinessRuleException(
                    "Application must be INTERVIEW_SCHEDULED (current: " + application.getStatus() + ")");
        }

        interview.setResult(request.result().name());
        interview.setEvaluation(request.evaluation());
        interview.setComments(request.comments());

        // PASSED / FAILED terminent la phase d'entretien ; ADDITIONAL_INTERVIEW la laisse ouverte
        if (request.result() != InterviewResult.ADDITIONAL_INTERVIEW) {
            applicationService.applyTransition(application, ApplicationStatus.INTERVIEW_COMPLETED);
        }
        return mapper.toResponse(interviewRepository.save(interview), true);
    }

    // ---------- méthodes privées ----------

    private Interview getOrThrow(Long id) {
        return interviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found with id " + id));
    }

    private Application getApplication(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id " + id));
    }

    private void apply(Interview i, InterviewRequest r) {
        i.setInterviewDate(r.interviewDate());
        i.setInterviewTime(r.interviewTime());
        i.setLocation(r.location());
        i.setVideoLink(r.videoLink());
        i.setInstructions(r.instructions());
        i.setInterviewerId(r.interviewerId());
    }

    private void validateLocation(InterviewRequest r) {
        boolean noLocation = r.location() == null || r.location().isBlank();
        boolean noLink = r.videoLink() == null || r.videoLink().isBlank();
        if (noLocation && noLink) {
            throw new BadRequestException("Provide a location or a video link");
        }
    }

    private void assertOwnerOrStaff(Application application, CurrentUser user) {
        boolean owner = application.getCandidate().getKeycloakId().equals(user.id());
        if (!user.isStaff() && !owner) {
            throw new ForbiddenException("You are not allowed to access this interview");
        }
    }

    private void requireStaff(CurrentUser user) {
        if (!user.isStaff()) {
            throw new ForbiddenException("Only HR or managers can perform this action");
        }
    }
}