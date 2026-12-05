package com.example.notificationservice.Kafka.Event.RecruitmentEventEnvelope;

public record ApplicationStatusChangedPayload(
        Long applicationId,
        String candidateKeycloakId,
        String newStatus,
        String jobOfferTitle
) {}
