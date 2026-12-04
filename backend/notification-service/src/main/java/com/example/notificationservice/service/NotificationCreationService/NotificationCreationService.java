package com.example.notificationservice.service.NotificationCreationService;

import com.example.notificationservice.Entity.Enum.NotificationType;

public interface NotificationCreationService {
     void create(Long recipientId, String title, String message, NotificationType type) ;
}
