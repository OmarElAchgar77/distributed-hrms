package com.example.notificationservice.service.NotificationCreationService;

import com.example.notificationservice.Entity.Enum.NotificationType;
import com.example.notificationservice.Entity.Notification;
import com.example.notificationservice.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationCreationServiceImpl
        implements NotificationCreationService {

    private final NotificationRepository notificationRepository;

    @Override
    @Transactional
    public void create(Long recipientId, String title, String message, NotificationType type) {

        if (recipientId == null) {
            log.warn("Cannot create notification: recipient is null");
            return;
        }

        Notification notification = Notification.builder()
                .recipientEmployeeId(recipientId)
                .title(title)
                .message(message)
                .type(type)
                .isRead(false)
                .build();

        notificationRepository.save(notification);
    }
}
