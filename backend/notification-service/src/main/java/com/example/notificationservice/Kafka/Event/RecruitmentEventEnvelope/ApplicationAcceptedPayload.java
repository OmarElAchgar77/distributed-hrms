package com.example.notificationservice.Kafka.Event.RecruitmentEventEnvelope;

public record ApplicationAcceptedPayload(
        Long applicationId,
        String candidateKeycloakId,
        Long jobOfferId,
        String jobOfferTitle,
        String plannedStartDate
) {}