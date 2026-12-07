package com.example.notificationservice.Kafka.Event.RecruitmentEventEnvelope;

public record ApplicationSubmittedPayload(
        Long applicationId,
        String candidateKeycloakId,
        Long jobOfferId,
        String jobOfferTitle,
        Long managerId
) {}