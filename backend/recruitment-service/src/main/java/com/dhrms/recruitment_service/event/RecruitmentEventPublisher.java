package com.dhrms.recruitment_service.event;

import com.dhrms.recruitment_service.domain.Application;
import com.dhrms.recruitment_service.domain.RecruitmentProposal;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Construit les événements dans la transaction en cours (les relations lazy sont lisibles ici).
 * L'envoi réel à Kafka se fait après le commit, dans KafkaEventSender.
 */
@Component
@RequiredArgsConstructor
public class RecruitmentEventPublisher {

    private static final String PRODUCER = "recruitment-service";

    private final ApplicationEventPublisher publisher;

    public void applicationSubmitted(Application a) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("applicationId", a.getId());
        payload.put("candidateKeycloakId", a.getCandidate().getKeycloakId());
        payload.put("jobOfferId", a.getJobOffer().getId());
        payload.put("jobOfferTitle", a.getJobOffer().getTitle());
        payload.put("managerId", a.getJobOffer().getManagerId());
        publish("application.submitted", a.getId(), payload);
    }

    public void statusChanged(Application a) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("applicationId", a.getId());
        payload.put("candidateKeycloakId", a.getCandidate().getKeycloakId());
        payload.put("newStatus", a.getStatus().name());
        payload.put("jobOfferTitle", a.getJobOffer().getTitle());
        publish("application.status.changed", a.getId(), payload);
    }

    public void applicationAccepted(Application a, RecruitmentProposal proposal) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("applicationId", a.getId());
        payload.put("candidateKeycloakId", a.getCandidate().getKeycloakId());
        payload.put("jobOfferId", a.getJobOffer().getId());
        payload.put("jobOfferTitle", a.getJobOffer().getTitle());
        payload.put("plannedStartDate", proposal.getPlannedStartDate());
        publish("application.accepted", a.getId(), payload);
    }

    private void publish(String eventType, Long applicationId, Map<String, Object> payload) {
        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("eventId", UUID.randomUUID().toString());
        envelope.put("eventType", eventType);
        envelope.put("eventVersion", 1);
        envelope.put("occurredAt", Instant.now());
        envelope.put("producer", PRODUCER);
        envelope.put("correlationId", null);
        envelope.put("payload", payload);

        publisher.publishEvent(
                new OutboundEvent(String.valueOf(applicationId), eventType, JsonWriter.write(envelope)));
    }
}