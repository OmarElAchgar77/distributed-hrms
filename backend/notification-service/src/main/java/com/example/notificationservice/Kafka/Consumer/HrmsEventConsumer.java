package com.example.notificationservice.Kafka.Consumer;

import com.example.notificationservice.Kafka.Event.LeaveEvent.*;
import com.example.notificationservice.service.NotificationService.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@KafkaListener(
        topics = {
                "hrms.leave.events",
                "hrms.leave-balance.events",
                "hrms.attendance.events",
        },
        groupId = "notification-service-group"
)
public class HrmsEventConsumer {

    private final NotificationService notificationService;

    @KafkaHandler
    public void handleLeaveRequested(LeaveRequestedEvent event) {
        log.info("Received LeaveRequestedEvent: {}", event);
        notificationService.onLeaveRequested(event);
    }

    @KafkaHandler
    public void handleLeaveApproved(LeaveApprovedEvent event) {
        log.info("Received LeaveApprovedEvent: {}", event);
        notificationService.onLeaveApproved(event);
    }

    @KafkaHandler
    public void handleLeaveRejected(LeaveRejectedEvent event) {
        log.info("Received LeaveRejectedEvent: {}", event);
        notificationService.onLeaveRejected(event);
    }

    @KafkaHandler
    public void handleLeaveCancelled(LeaveCancelledEvent event) {
        log.info("Received LeaveCancelledEvent: {}", event);
        notificationService.onLeaveCancelled(event);
    }

    @KafkaHandler
    public void handleBalanceUpdated(LeaveBalanceUpdatedEvent event) {
        log.info("Received LeaveBalanceUpdatedEvent: {}", event);
        notificationService.onBalanceUpdated(event);
    }

    @KafkaHandler
    public void handleAbsenceRecorded(AbsenceRecordedEvent event) {
        log.info("Received AbsenceRecordedEvent: {}", event);
        notificationService.onAbsenceRecorded(event);
    }

    // Sécurité : attrape tout événement inconnu pour éviter de bloquer la partition Kafka
    @KafkaHandler(isDefault = true)
    public void handleUnknown(Object unknownEvent) {
        log.warn("Événement inconnu reçu sur Kafka : {}", unknownEvent);
    }
}