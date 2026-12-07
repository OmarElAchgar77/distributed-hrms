package com.hrms.payroll.event;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.hrms.payroll.service.PayrollAbsenceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

@Component
public class LeaveEventConsumer {
    private static final Logger log = LoggerFactory.getLogger(LeaveEventConsumer.class);

    private final JsonMapper jsonMapper;
    private final PayrollAbsenceService absenceService;

    public LeaveEventConsumer(JsonMapper jsonMapper, PayrollAbsenceService absenceService) {
        this.jsonMapper = jsonMapper;
        this.absenceService = absenceService;
    }

    @KafkaListener(
            topics = "${app.kafka.topics.leave-events}",
            groupId = "${spring.kafka.consumer.group-id}")
    public void consumeLeaveEvent(
            String payload,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.RECEIVED_TIMESTAMP) long receivedTimestamp) {

        JsonNode event = readEvent(payload);
        String leaveId = text(event, "leaveId");

        // LeaveApprovedEvent contains validatorId and the complete date range.
        // LeaveRequestedEvent contains leaveType instead, so it is ignored.
        boolean approved = !leaveId.isBlank()
                && event.hasNonNull("validatorId")
                && !event.hasNonNull("leaveType")
                && hasText(event, "startDate")
                && hasText(event, "endDate");

        if (approved) {
            UUID eventId = deterministicEventId(topic, receivedTimestamp, payload);
            Instant occurredAt = eventInstant(receivedTimestamp);
            Long employeeId = requiredLong(event, "employeeId");

            withCorrelation(eventId, () -> {
                absenceService.recordLeaveOrAbsence(
                        "LEAVE",
                        leaveId,
                        eventId,
                        occurredAt,
                        employeeId,
                        requiredDate(event, "startDate"),
                        requiredDate(event, "endDate"),
                        true,
                        false
                );
                log.info("Stored approved leave {} for employee {}", leaveId, employeeId);
            });
            return;
        }

        // LeaveCancelledEvent has a reason but no validatorId.
        // Rejected and requested leave events do not affect payroll.
        boolean cancelled = !leaveId.isBlank()
                && hasText(event, "reason")
                && !event.hasNonNull("validatorId");

        if (cancelled) {
            UUID eventId = deterministicEventId(topic, receivedTimestamp, payload);
            Instant occurredAt = eventInstant(receivedTimestamp);

            withCorrelation(eventId, () -> {
                absenceService.cancelLeaveOrAbsence("LEAVE", leaveId, eventId, occurredAt);
                log.info("Cancelled payroll leave record {}", leaveId);
            });
            return;
        }

        log.debug("Ignoring non-payroll Leave Service event on {}", topic);
    }

    @KafkaListener(
            topics = "${app.kafka.topics.attendance-events}",
            groupId = "${spring.kafka.consumer.group-id}")
    public void consumeAttendanceEvent(
            String payload,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.RECEIVED_TIMESTAMP) long receivedTimestamp) {

        JsonNode event = readEvent(payload);

        String absenceId = text(event, "absenceId");
        if (absenceId.isBlank()) {
            log.debug("Ignoring non-absence attendance event on {}", topic);
            return;
        }

        Long employeeId = requiredLong(event, "employeeId");
        LocalDate absenceDate = requiredDate(event, "absenceDate");
        String absenceType = text(event, "absenceType").toUpperCase(Locale.ROOT);

        final boolean paid;
        final boolean deductionEligible;

        switch (absenceType) {
            case "UNJUSTIFIED" -> {
                paid = false;
                deductionEligible = true;
            }
            case "JUSTIFIED", "ANNUAL_LEAVE" -> {
                paid = true;
                deductionEligible = false;
            }
            default -> {
                log.warn("Ignoring unsupported absence type '{}' for record {}",
                        absenceType, absenceId);
                return;
            }
        }

        UUID eventId = deterministicEventId(topic, receivedTimestamp, payload);
        Instant occurredAt = eventInstant(receivedTimestamp);

        withCorrelation(eventId, () -> {
            absenceService.recordLeaveOrAbsence(
                    "ABSENCE",
                    absenceId,
                    eventId,
                    occurredAt,
                    employeeId,
                    absenceDate,
                    absenceDate,
                    paid,
                    deductionEligible
            );
            log.info("Stored {} absence {} for employee {} (paid={}, deductionEligible={})",
                    absenceType, absenceId, employeeId, paid, deductionEligible);
        });
    }

    private JsonNode readEvent(String payload) {
        try {
            return jsonMapper.readTree(payload);
        } catch (JacksonException ex) {
            throw new IllegalArgumentException("Invalid Leave/Attendance event JSON", ex);
        }
    }

    private UUID deterministicEventId(String topic, long timestamp, String payload) {
        if (timestamp < 0) {
            throw new IllegalArgumentException("Kafka event must include a valid record timestamp");
        }
        String identity = topic + "|" + timestamp + "|" + payload;
        return UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8));
    }

    private Instant eventInstant(long timestamp) {
        if (timestamp < 0) {
            throw new IllegalArgumentException("Kafka event must include a valid record timestamp");
        }
        return Instant.ofEpochMilli(timestamp);
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() ? "" : value.asText("");
    }

    private boolean hasText(JsonNode node, String field) {
        return !text(node, field).isBlank();
    }

    private Long requiredLong(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (!value.canConvertToLong() || value.asLong() <= 0) {
            throw new IllegalArgumentException("Event must include a valid " + field);
        }
        return value.asLong();
    }

    private LocalDate requiredDate(JsonNode node, String field) {
        String value = text(node, field);
        if (value.isBlank()) {
            throw new IllegalArgumentException("Event must include " + field);
        }
        return LocalDate.parse(value);
    }

    private void withCorrelation(UUID eventId, Runnable action) {
        MDC.put("correlationId", eventId.toString());
        try {
            action.run();
        } finally {
            MDC.remove("correlationId");
        }
    }
}
