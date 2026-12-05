package com.example.notificationservice.service.RecruitmentNotificationHandler;

import com.example.notificationservice.Client.CircuitBreakerFallBack.EmployeeClientService;
import com.example.notificationservice.Entity.Enum.NotificationType;
import com.example.notificationservice.Kafka.Event.RecruitmentEventEnvelope.ApplicationAcceptedPayload;
import com.example.notificationservice.Kafka.Event.RecruitmentEventEnvelope.ApplicationStatusChangedPayload;
import com.example.notificationservice.Kafka.Event.RecruitmentEventEnvelope.ApplicationSubmittedPayload;
import com.example.notificationservice.dto.EmployeeDTO.EmployeeResponseDto;
import com.example.notificationservice.service.NotificationCreationService.NotificationCreationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecruitmentNotificationHandlerImp implements RecruitmentNotificationHandler {

    private final EmployeeClientService employeeClientService;
    private final NotificationCreationService notificationCreationService;

    // 1. application.submitted -> Notify Offer Manager + all HR_ADMINs
    @Override
    public void onApplicationSubmitted(ApplicationSubmittedPayload payload) {
        String title = "New Job Application Submitted";
        String message = "A new application (#" + payload.applicationId() + ") has been submitted for the position \"" +
                payload.jobOfferTitle() + "\".";

        if (payload.managerId() != null) {
            notificationCreationService.create(payload.managerId(), title, message, NotificationType.APPLICATION_SUBMITTED);
        }

        employeeClientService.getHrAdmins().stream()
                .map(EmployeeResponseDto::id)
                .filter(hrId -> !hrId.equals(payload.managerId()))
                .forEach(hrId -> notificationCreationService.create(hrId, title, message, NotificationType.APPLICATION_SUBMITTED));
    }

    // 2. application.status.changed -> Resolve candidateKeycloakId to employeeId via employee-service
    @Override
    public void onApplicationStatusChanged(ApplicationStatusChangedPayload payload) {
        if (payload.candidateKeycloakId() == null) return;

        EmployeeResponseDto candidate = employeeClientService.getEmployeeByKeycloakId(payload.candidateKeycloakId());
        if (candidate == null || candidate.id() == null) {
            log.warn("Candidate with keycloakId={} not found in employee-service, notification skipped.",
                    payload.candidateKeycloakId());
            return;
        }

        String title = "Application Status Updated";
        String message = buildCandidateStatusMessage(payload.newStatus(), payload.jobOfferTitle());

        notificationCreationService.create(
                candidate.id(),
                title,
                message,
                NotificationType.APPLICATION_STATUS_CHANGED
        );
    }

    // 3. application.accepted -> Notify all HR_ADMINs
    @Override
    public void onApplicationAccepted(ApplicationAcceptedPayload payload) {
        String title = "Job Offer Accepted";
        String message = "Candidate (" + payload.candidateKeycloakId() + ") has accepted the offer for \"" +
                payload.jobOfferTitle() + "\" (#" + payload.applicationId() + "). Planned start date: " +
                payload.plannedStartDate() + ".";

        employeeClientService.getHrAdmins().stream()
                .map(EmployeeResponseDto::id)
                .forEach(hrId -> notificationCreationService.create(hrId, title, message, NotificationType.APPLICATION_ACCEPTED));
    }

    // HELPER : Construction du message selon les 9 statuts possibles du recrutement
    private String buildCandidateStatusMessage(String newStatus, String jobOfferTitle) {
        return switch (newStatus) {
            case "UNDER_REVIEW" -> "Your application for the position \"" + jobOfferTitle + "\" is currently under review.";
            case "SHORTLISTED" -> "Good news! Your application for \"" + jobOfferTitle + "\" has been shortlisted.";
            case "INTERVIEW_SCHEDULED" -> "An interview has been scheduled for your application for \"" + jobOfferTitle + "\".";
            case "INTERVIEW_COMPLETED" -> "Your interview for \"" + jobOfferTitle + "\" has been completed. We will get back to you soon.";
            case "ACCEPTED" -> "Congratulations! Your application for \"" + jobOfferTitle + "\" has been accepted.";
            case "OFFER_SENT" -> "A job offer has been sent to you for the position \"" + jobOfferTitle + "\".";
            case "OFFER_ACCEPTED" -> "Your acceptance of the offer for \"" + jobOfferTitle + "\" has been recorded. Welcome aboard!";
            case "REJECTED" -> "We regret to inform you that your application for \"" + jobOfferTitle + "\" was not selected.";
            case "WITHDRAWN" -> "Your application for \"" + jobOfferTitle + "\" has been withdrawn.";
            default -> "The status of your application for \"" + jobOfferTitle + "\" has changed to: " + newStatus + ".";
        };
    }
}


