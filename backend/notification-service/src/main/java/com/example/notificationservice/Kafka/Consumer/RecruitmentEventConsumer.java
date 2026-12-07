package com.example.notificationservice.Kafka.Consumer;

import com.example.notificationservice.Kafka.Event.RecruitmentEventEnvelope.ApplicationAcceptedPayload;
import com.example.notificationservice.Kafka.Event.RecruitmentEventEnvelope.ApplicationStatusChangedPayload;
import com.example.notificationservice.Kafka.Event.RecruitmentEventEnvelope.ApplicationSubmittedPayload;
import com.example.notificationservice.Kafka.Event.RecruitmentEventEnvelope.RecruitmentEventEnvelope;
import com.example.notificationservice.service.RecruitmentNotificationHandler.RecruitmentNotificationHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class RecruitmentEventConsumer {

    private final RecruitmentNotificationHandler recruitmentNotificationHandler;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "hr.recruitment.events",
            groupId = "notification-service-group",
            properties = {
                    "spring.json.use.type.headers=false",
                    "spring.json.value.default.type=com.example.notificationservice.Kafka.Event.RecruitmentEventEnvelope.RecruitmentEventEnvelope"
            }
    )
    public void consumeRecruitmentEvent(RecruitmentEventEnvelope envelope) {
        if (envelope == null || envelope.eventType() == null || envelope.payload() == null) {
            log.warn("Événement recrutement invalide reçu : {}", envelope);
            return;
        }

        try {
            switch (envelope.eventType()) {
                case "application.submitted" -> {
                    ApplicationSubmittedPayload data = objectMapper.treeToValue(
                            envelope.payload(), ApplicationSubmittedPayload.class);
                    recruitmentNotificationHandler.onApplicationSubmitted(data);
                }
                case "application.status.changed" -> {
                    ApplicationStatusChangedPayload data = objectMapper.treeToValue(
                            envelope.payload(), ApplicationStatusChangedPayload.class);
                    recruitmentNotificationHandler.onApplicationStatusChanged(data);
                }
                case "application.accepted" -> {
                    ApplicationAcceptedPayload data = objectMapper.treeToValue(
                            envelope.payload(), ApplicationAcceptedPayload.class);
                    recruitmentNotificationHandler.onApplicationAccepted(data);
                }
                default -> log.warn("Type d'événement recrutement inconnu : {}", envelope.eventType());
            }
        } catch (Exception e) {
            log.error("Erreur lors du traitement de l'événement recrutement {} : {}", envelope.eventType(), e.getMessage(), e);
        }
    }
}
