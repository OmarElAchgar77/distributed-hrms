package com.dhrms.recruitment_service.event;

/** Événement prêt à être envoyé : la clé Kafka, le type, et le JSON complet. */
public record OutboundEvent(String key, String eventType, String json) {
}