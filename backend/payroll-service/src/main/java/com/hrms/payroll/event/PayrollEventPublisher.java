package com.hrms.payroll.event;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import com.hrms.payroll.entity.OutboxEvent;
import com.hrms.payroll.repository.OutboxEventRepository;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
public class PayrollEventPublisher {
    private final OutboxEventRepository outboxRepository;
    private final JsonMapper jsonMapper;
    private final String topic;

    public PayrollEventPublisher(OutboxEventRepository outboxRepository, JsonMapper jsonMapper,
                                 @Value("${app.kafka.topics.payroll-events}") String topic) {
        this.outboxRepository = outboxRepository;
        this.jsonMapper = jsonMapper;
        this.topic = topic;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(String eventType, Long aggregateId, Map<String, Object> data) {
        String correlationId = MDC.get("correlationId");
        if (correlationId == null || correlationId.isBlank()) correlationId = UUID.randomUUID().toString();
        UUID eventId = UUID.randomUUID();
        EventEnvelope event = new EventEnvelope(eventId, eventType, 1, Instant.now(),
                "payroll-service", correlationId, data);
        try {
            String payload = jsonMapper.writeValueAsString(event);
            outboxRepository.save(new OutboxEvent(eventId, topic, String.valueOf(aggregateId), payload));
        } catch (JacksonException ex) {
            throw new IllegalStateException("Cannot serialize payroll event " + eventType, ex);
        }
    }
}
