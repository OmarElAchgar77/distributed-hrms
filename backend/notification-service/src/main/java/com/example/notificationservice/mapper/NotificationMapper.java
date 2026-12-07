package com.example.notificationservice.mapper;


import com.example.notificationservice.Entity.Notification;
import com.example.notificationservice.dto.response.NotificationResponse;

public final class NotificationMapper {

    private NotificationMapper() {}

    public static NotificationResponse toDto(Notification notification) {
        if (notification == null) {
            return null;
        }
        return new NotificationResponse(
                notification.getId(),
                notification.getRecipientEmployeeId(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getType(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}