package com.example.notificationservice.Kafka.Consumer;

import com.example.notificationservice.Kafka.Event.LeaveEvent.*;
import com.example.notificationservice.service.AttendanceNotificationHandler.AttendanceNotificationHandler;
import com.example.notificationservice.service.BalanceNotificationHandler.BalanceNotificationHandler;
import com.example.notificationservice.service.LeaveNotificationHandler.LeaveNotificationHandler;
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

    private final LeaveNotificationHandler leaveHandler;
    private final BalanceNotificationHandler balanceHandler;
    private final AttendanceNotificationHandler attendanceHandler;

    @KafkaHandler
    public void handleLeaveRequested(LeaveRequestedEvent event) {
        log.info("Received LeaveRequestedEvent: {}", event);
        leaveHandler.onLeaveRequested(event);
    }

    @KafkaHandler
    public void handleLeaveApproved(LeaveApprovedEvent event) {
        log.info("Received LeaveApprovedEvent: {}", event);
        leaveHandler.onLeaveApproved(event);
    }

    @KafkaHandler
    public void handleLeaveRejected(LeaveRejectedEvent event) {
        log.info("Received LeaveRejectedEvent: {}", event);
        leaveHandler.onLeaveRejected(event);
    }

    @KafkaHandler
    public void handleLeaveCancelled(LeaveCancelledEvent event) {
        log.info("Received LeaveCancelledEvent: {}", event);
        leaveHandler.onLeaveCancelled(event);
    }

    @KafkaHandler
    public void handleBalanceUpdated(LeaveBalanceUpdatedEvent event) {
        log.info("Received LeaveBalanceUpdatedEvent: {}", event);
        balanceHandler.onBalanceUpdated(event);
    }

    @KafkaHandler
    public void handleAbsenceRecorded(AbsenceRecordedEvent event) {
        log.info("Received AbsenceRecordedEvent: {}", event);
        attendanceHandler.onAbsenceRecorded(event);
    }

    // Sécurité : attrape tout événement inconnu pour éviter de bloquer la partition Kafka
    @KafkaHandler(isDefault = true)
    public void handleUnknown(Object unknownEvent) {
        log.warn("Événement inconnu reçu sur Kafka : {}", unknownEvent);
    }
}