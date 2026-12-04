package com.example.notificationservice.service.NotificationService;


import com.example.notificationservice.Client.CircuitBreakerFallBack.EmployeeClientService;
import com.example.notificationservice.Entity.Enum.NotificationType;
import com.example.notificationservice.Entity.Notification;
import com.example.notificationservice.Exceptions.NotificationNotFoundException.NotificationNotFoundException;
import com.example.notificationservice.Kafka.Event.LeaveEvent.*;
import com.example.notificationservice.config.Security.SecurityUtils;
import com.example.notificationservice.dto.EmployeeDTO.EmployeeResponseDto;
import com.example.notificationservice.dto.response.NotificationResponse;
import com.example.notificationservice.dto.response.UnreadCountResponse;
import com.example.notificationservice.mapper.NotificationMapper;
import com.example.notificationservice.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImp implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final EmployeeClientService employeeClientService;
    private final TransactionTemplate transactionTemplate;

    // 1. TRAITEMENT DES ÉVÉNEMENTS KAFKA (IN-APP UNIQUEMENT)

    @Override
    public void onLeaveRequested(LeaveRequestedEvent event) {

        EmployeeResponseDto employee =
                employeeClientService.getEmployeeById(event.employeeId());

        Long recipientId = (employee.managerId() != null)
                ? employee.managerId()
                : event.employeeId();

        String title = "New Leave Request";

        String message = employee.firstName() + " " + employee.lastName() +
                " has requested leave (" + event.leaveType() + ") from " +
                event.startDate() + " to " + event.endDate() + ".";

        saveNotification(
                recipientId,
                title,
                message,
                NotificationType.LEAVE_REQUESTED
        );
    }

    @Override
    public void onLeaveApproved(LeaveApprovedEvent event) {

        String title = "Leave Request Approved";

        String message = "Your leave request (#" + event.leaveId() + ") from " +
                event.startDate() + " to " + event.endDate() +
                " has been approved.";

        saveNotification(
                event.employeeId(),
                title,
                message,
                NotificationType.LEAVE_APPROVED
        );
    }

    @Override
    public void onLeaveRejected(LeaveRejectedEvent event) {

        String title = "Leave Request Rejected";

        String message = "Your leave request (#" + event.leaveId() +
                ") has been rejected. Reason: " + event.reason() + ".";

        saveNotification(
                event.employeeId(),
                title,
                message,
                NotificationType.LEAVE_REJECTED
        );
    }

    @Override
    public void onLeaveCancelled(LeaveCancelledEvent event) {

        String title = "Leave Request Cancelled";

        String message = "Your leave request (#" + event.leaveId() +
                ") has been cancelled. Reason: " + event.reason() + ".";

        saveNotification(
                event.employeeId(),
                title,
                message,
                NotificationType.LEAVE_CANCELLED
        );
    }

    @Override
    public void onBalanceUpdated(LeaveBalanceUpdatedEvent event) {

        String title = "Leave Balance Updated";

        String message = "Your leave balance (" + event.leaveType() +
                ") has changed from " + event.previousBalance() +
                " to " + event.newBalance() + " days.";

        saveNotification(
                event.employeeId(),
                title,
                message,
                NotificationType.BALANCE_UPDATED
        );
    }

    @Override
    public void onAbsenceRecorded(AbsenceRecordedEvent event) {

        String title = "Absence Recorded";

        String message = "An absence (" + event.absenceType() +
                ") has been recorded for " + event.absenceDate() + ".";

        saveNotification(
                event.employeeId(),
                title,
                message,
                NotificationType.ABSENCE_RECORDED
        );
    }


    // Private helper method
    private void saveNotification(
            Long recipientId,
            String title,
            String message,
            NotificationType type
    ) {

        if (recipientId == null) {
            log.warn(
                    "Cannot create notification '{}': recipientId is null",
                    title
            );
            return;
        }

        transactionTemplate.executeWithoutResult(status -> {

            Notification notification = Notification.builder()
                    .recipientEmployeeId(recipientId)
                    .title(title)
                    .message(message)
                    .type(type)
                    .isRead(false)
                    .build();

            notificationRepository.save(notification);
        });
    }

    // 2. ENDPOINTS REST (/api/notifications/**)

    @Override
    public Page<NotificationResponse> getMyNotifications(Pageable pageable) {
        Long currentEmployeeId = employeeClientService.getCurrentEmployee().id();
        return notificationRepository
                .findByRecipientEmployeeIdOrderByCreatedAtDesc(currentEmployeeId, pageable)
                .map(NotificationMapper::toDto);
    }

    @Override
    public Page<NotificationResponse> getAllNotifications(Pageable pageable) {
        if (SecurityUtils.isHrAdmin()) {
            return notificationRepository
                    .findAllByOrderByCreatedAtDesc(pageable)
                    .map(NotificationMapper::toDto);
        }

        Long currentEmployeeId = employeeClientService.getCurrentEmployee().id();

        if (SecurityUtils.isManager()) {
            List<Long> scopeIds = employeeClientService.getTeam(currentEmployeeId).stream()
                    .map(EmployeeResponseDto::id)
                    .collect(Collectors.toCollection(ArrayList::new));
            scopeIds.add(currentEmployeeId);

            return notificationRepository
                    .findByRecipientEmployeeIdInOrderByCreatedAtDesc(scopeIds, pageable)
                    .map(NotificationMapper::toDto);
        }

        return notificationRepository
                .findByRecipientEmployeeIdOrderByCreatedAtDesc(currentEmployeeId, pageable)
                .map(NotificationMapper::toDto);
    }

    @Override
    public NotificationResponse getNotificationById(Long id) {
        Notification notification = findNotificationById(id);

        if (!SecurityUtils.isHrAdmin()) {
            Long currentEmployeeId = employeeClientService.getCurrentEmployee().id();
            if (!notification.getRecipientEmployeeId().equals(currentEmployeeId)) {
                throw new AccessDeniedException("You are not authorized to view this notification");
            }
        }

        return NotificationMapper.toDto(notification);
    }

    @Override
    public NotificationResponse markAsRead(Long id) {
        Long currentEmployeeId = SecurityUtils.isHrAdmin()
                ? null
                : employeeClientService.getCurrentEmployee().id();

        return transactionTemplate.execute(status -> {
            Notification notification = findNotificationById(id);

            if (currentEmployeeId != null && !notification.getRecipientEmployeeId().equals(currentEmployeeId)) {
                throw new AccessDeniedException("You can only mark your own notifications as read");
            }

            if (!notification.isRead()) {
                notification.setRead(true);
                notification = notificationRepository.save(notification);
            }

            return NotificationMapper.toDto(notification);
        });
    }

    @Override
    public void markAllAsRead() {
        Long currentEmployeeId = employeeClientService.getCurrentEmployee().id();

        transactionTemplate.executeWithoutResult(status ->
                notificationRepository.markAllAsReadByRecipientId(currentEmployeeId)
        );
    }

    @Override
    public UnreadCountResponse getUnreadCount() {
        Long currentEmployeeId = employeeClientService.getCurrentEmployee().id();
        long count = notificationRepository.countByRecipientEmployeeIdAndIsReadFalse(currentEmployeeId);
        return new UnreadCountResponse(count);
    }

    @Override
    public void deleteNotification(Long id) {
        Long currentEmployeeId = SecurityUtils.isHrAdmin()
                ? null
                : employeeClientService.getCurrentEmployee().id();

        transactionTemplate.executeWithoutResult(status -> {
            Notification notification = findNotificationById(id);

            if (currentEmployeeId != null && !notification.getRecipientEmployeeId().equals(currentEmployeeId)) {
                throw new AccessDeniedException("You are not authorized to delete this notification");
            }

            notificationRepository.delete(notification);
        });
    }

    private Notification findNotificationById(Long id) {
        return notificationRepository.findById(id)
                .orElseThrow(() -> new NotificationNotFoundException("Notification not found with id: " + id));
    }
}