package com.dhrms.recruitment_service.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class KafkaEventSender {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String topic;

    public KafkaEventSender(KafkaTemplate<String, String> kafkaTemplate,
                            @Value("${app.kafka.topic}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    /** Appelé seulement si la transaction métier a été validée (commit). */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void send(OutboundEvent event) {
        try {
            kafkaTemplate.send(topic, event.key(), event.json())
                    .whenComplete((result, error) -> {
                        if (error != null) {
                            log.error("Kafka send FAILED eventType={} key={}", event.eventType(), event.key(), error);
                        } else {
                            log.info("Kafka event sent eventType={} key={} partition={} offset={}",
                                    event.eventType(), event.key(),
                                    result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                        }
                    });
        } catch (Exception e) {
            // Kafka ne doit jamais faire échouer l'opération métier déjà validée
            log.error("Kafka send FAILED eventType={} key={}", event.eventType(), event.key(), e);
        }
    }
}