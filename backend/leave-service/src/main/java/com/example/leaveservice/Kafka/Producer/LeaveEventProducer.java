package com.example.leaveservice.Kafka.Producer;

import com.example.leaveservice.Kafka.Event.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LeaveEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public static final String LEAVE_EVENTS_TOPIC = "hrms.leave.events";
    public static final String LEAVE_BALANCE_EVENTS_TOPIC = "hrms.leave-balance.events";
    public static final String ATTENDANCE_EVENTS_TOPIC = "hrms.attendance.events";

    public void publishLeaveEvent(Long employeeId, Object event) {
        send(LEAVE_EVENTS_TOPIC, employeeId.toString(), event);
    }

    public void publishLeaveBalanceEvent(LeaveBalanceUpdatedEvent event) {
        send(LEAVE_BALANCE_EVENTS_TOPIC, event.employeeId().toString(), event);
    }

    public void publishAttendanceOrAbsenceEvent(Long employeeId, Object event) {
        send(ATTENDANCE_EVENTS_TOPIC, employeeId.toString(), event);
    }

    private void send(String topic, String key, Object event) {
        kafkaTemplate.send(topic, key, event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Kafka error on topic [{}] for {}: {}",
                                topic, event.getClass().getSimpleName(), ex.getMessage());
                    } else {
                        log.info("Published {} to [{}] (partition={}, offset={})",
                                event.getClass().getSimpleName(), topic,
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }
}
