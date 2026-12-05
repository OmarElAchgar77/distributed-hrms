package com.hrms.payroll.event;

import com.hrms.payroll.entity.OutboxEvent;
import com.hrms.payroll.repository.OutboxEventRepository;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.time.Instant;

@Component
public class OutboxDispatcher {
    private static final Logger log = LoggerFactory.getLogger(OutboxDispatcher.class);
    private final OutboxEventRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OutboxDispatcher(OutboxEventRepository repository, KafkaTemplate<String, String> kafkaTemplate) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval:1000}")
    @Transactional
    public void dispatchPending() {
        List<OutboxEvent> pending = repository
                .findTop50ByPublishedAtIsNullAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(Instant.now());
        for (OutboxEvent event : pending) {
            try {
                RecordMetadata ignored = kafkaTemplate.send(event.getTopic(), event.getMessageKey(), event.getPayload())
                        .get(10, TimeUnit.SECONDS).getRecordMetadata();
                event.markPublished();
                log.debug("Published outbox event {} to {} partition {}", event.getEventId(),
                        event.getTopic(), ignored.partition());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                event.registerFailure("Interrupted while publishing event " + event.getEventId());
                log.warn("Interrupted while publishing outbox event {}", event.getEventId());
                break;
            } catch (ExecutionException | TimeoutException | RuntimeException ex) {
                event.registerFailure(ex.getMessage());
                log.warn("Could not publish outbox event {}; retry scheduled", event.getEventId(), ex);
            }
        }
    }
}
