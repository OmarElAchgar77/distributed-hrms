package com.example.notificationservice.controller.NotificationController;

import com.example.notificationservice.dto.response.NotificationResponse;
import com.example.notificationservice.dto.response.UnreadCountResponse;
import com.example.notificationservice.service.NotificationService.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class NotificationControllerImp implements NotificationController {

    private final NotificationService notificationService;

    // 1. GET /api/notifications/me - Mes notifications
    @Override
    @PreAuthorize("hasAnyAuthority('EMPLOYEE', 'MANAGER', 'HR_ADMIN')")
    public ResponseEntity<Page<NotificationResponse>> getMyNotifications(
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(notificationService.getMyNotifications(pageable));
    }

    // 2. GET /api/notifications - Liste selon le rôle (HR_ADMIN: tout, MANAGER: équipe, EMPLOYEE: soi)
    @Override
    @PreAuthorize("hasAnyAuthority('EMPLOYEE', 'MANAGER', 'HR_ADMIN')")
    public ResponseEntity<Page<NotificationResponse>> getAllNotifications(
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(notificationService.getAllNotifications(pageable));
    }

    // 3. GET /api/notifications/{id} - Détail d'une notification
    @Override
    @PreAuthorize("hasAnyAuthority('EMPLOYEE', 'MANAGER', 'HR_ADMIN')")
    public ResponseEntity<NotificationResponse> getNotificationById(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.getNotificationById(id));
    }

    // 4. PATCH /api/notifications/{id}/read - Marquer une notification comme lue
    @Override
    @PreAuthorize("hasAnyAuthority('EMPLOYEE', 'MANAGER', 'HR_ADMIN')")
    public ResponseEntity<NotificationResponse> markAsRead(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.markAsRead(id));
    }

    // 5. PATCH /api/notifications/read-all - Tout marquer comme lu
    @Override
    @PreAuthorize("hasAnyAuthority('EMPLOYEE', 'MANAGER', 'HR_ADMIN')")
    public ResponseEntity<Void> markAllAsRead() {
        notificationService.markAllAsRead();
        return ResponseEntity.noContent().build(); // 204 No Content
    }

    // 6. GET /api/notifications/unread-count - Nombre de notifications non lues
    @Override
    @PreAuthorize("hasAnyAuthority('EMPLOYEE', 'MANAGER', 'HR_ADMIN')")
    public ResponseEntity<UnreadCountResponse> getUnreadCount() {
        return ResponseEntity.ok(notificationService.getUnreadCount());
    }

    // 7. DELETE /api/notifications/{id} - Supprimer sa notification
    @Override
    @PreAuthorize("hasAnyAuthority('EMPLOYEE', 'MANAGER', 'HR_ADMIN')")
    public ResponseEntity<Void> deleteNotification(@PathVariable Long id) {
        notificationService.deleteNotification(id);
        return ResponseEntity.noContent().build(); // 204 No Content
    }
}

