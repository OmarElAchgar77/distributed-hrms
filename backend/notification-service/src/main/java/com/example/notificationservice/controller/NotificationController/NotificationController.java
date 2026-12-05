package com.example.notificationservice.controller.NotificationController;

import com.example.notificationservice.dto.response.NotificationResponse;
import com.example.notificationservice.dto.response.UnreadCountResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RequestMapping("/api/notifications")
public interface NotificationController {

    @GetMapping("/me")
    ResponseEntity<Page<NotificationResponse>> getMyNotifications(Pageable pageable);

    @GetMapping
    ResponseEntity<Page<NotificationResponse>> getAllNotifications(Pageable pageable);

    @GetMapping("/{id}")
    ResponseEntity<NotificationResponse> getNotificationById(@PathVariable Long id);

    @PatchMapping("/{id}/read")
    ResponseEntity<NotificationResponse> markAsRead(@PathVariable Long id);

    @PatchMapping("/read-all")
    ResponseEntity<Void> markAllAsRead();

    @GetMapping("/unread-count")
    ResponseEntity<UnreadCountResponse> getUnreadCount();

    @DeleteMapping("/{id}")
    ResponseEntity<Void> deleteNotification(@PathVariable Long id);
}