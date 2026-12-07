package com.example.notificationservice.dto.response;

import com.example.notificationservice.Entity.Enum.NotificationType;

import java.time.LocalDateTime;

public record NotificationResponse(
        Long id,
        Long recipientEmployeeId,
        String title,
        String message,
        NotificationType type,
        boolean isRead,
        LocalDateTime createdAt
) {}