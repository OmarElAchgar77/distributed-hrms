package com.example.notificationservice.Kafka.Event.RecruitmentEventEnvelope;

import tools.jackson.databind.JsonNode;

import java.time.Instant;

public record RecruitmentEventEnvelope(
        String eventId,
        String eventType,
        Integer eventVersion,
        Instant occurredAt,
        String producer,
        String correlationId,
        JsonNode payload
) {}
