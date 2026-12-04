package com.example.notificationservice.service.NotificationService;

import com.example.notificationservice.Kafka.Event.LeaveEvent.*;
import com.example.notificationservice.dto.response.NotificationResponse;
import com.example.notificationservice.dto.response.UnreadCountResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationService {

    // Méthodes déclenchées par Kafka (DTOs typés)
    void onLeaveRequested(LeaveRequestedEvent event);
    void onLeaveApproved(LeaveApprovedEvent event);
    void onLeaveRejected(LeaveRejectedEvent event);
    void onLeaveCancelled(LeaveCancelledEvent event);
    void onBalanceUpdated(LeaveBalanceUpdatedEvent event);
    void onAbsenceRecorded(AbsenceRecordedEvent event);

    // Endpoints REST (/api/notifications/**)
    Page<NotificationResponse> getMyNotifications(Pageable pageable);
    Page<NotificationResponse> getAllNotifications(Pageable pageable);
    NotificationResponse getNotificationById(Long id);
    NotificationResponse markAsRead(Long id);
    void markAllAsRead();
    UnreadCountResponse getUnreadCount();
    void deleteNotification(Long id);
}
