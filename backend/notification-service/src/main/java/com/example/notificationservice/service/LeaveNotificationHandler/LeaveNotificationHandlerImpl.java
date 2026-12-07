package com.example.notificationservice.service.LeaveNotificationHandler;

import com.example.notificationservice.Client.CircuitBreakerFallBack.EmployeeClientService;
import com.example.notificationservice.Entity.Enum.NotificationType;
import com.example.notificationservice.Kafka.Event.LeaveEvent.LeaveApprovedEvent;
import com.example.notificationservice.Kafka.Event.LeaveEvent.LeaveCancelledEvent;
import com.example.notificationservice.Kafka.Event.LeaveEvent.LeaveRejectedEvent;
import com.example.notificationservice.Kafka.Event.LeaveEvent.LeaveRequestedEvent;
import com.example.notificationservice.dto.EmployeeDTO.EmployeeResponseDto;
import com.example.notificationservice.service.NotificationCreationService.NotificationCreationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class LeaveNotificationHandlerImpl implements LeaveNotificationHandler {

    private final EmployeeClientService employeeClientService;
    private final NotificationCreationService notificationCreationService;

    @Override
    public void onLeaveRequested(LeaveRequestedEvent event) {

        EmployeeResponseDto employee =
                employeeClientService.getEmployeeById(event.employeeId());

        Long recipientId = employee.managerId() != null
                ? employee.managerId()
                : event.employeeId();

        String title = "New Leave Request";

        String message = employee.firstName() + " "
                + employee.lastName()
                + " has requested leave (" + event.leaveType()
                + ") from " + event.startDate()
                + " to " + event.endDate() + ".";

        notificationCreationService.create(
                recipientId,
                title,
                message,
                NotificationType.LEAVE_REQUESTED
        );
    }

    @Override
    public void onLeaveApproved(LeaveApprovedEvent event) {

        notificationCreationService.create(
                event.employeeId(),
                "Leave Request Approved",
                "Your leave request (#" + event.leaveId()
                        + ") from " + event.startDate()
                        + " to " + event.endDate()
                        + " has been approved.",
                NotificationType.LEAVE_APPROVED
        );
    }

    @Override
    public void onLeaveRejected(LeaveRejectedEvent event) {

        notificationCreationService.create(
                event.employeeId(),
                "Leave Request Rejected",
                "Your leave request (#" + event.leaveId()
                        + ") has been rejected. Reason: "
                        + event.reason() + ".",
                NotificationType.LEAVE_REJECTED
        );
    }

    @Override
    public void onLeaveCancelled(LeaveCancelledEvent event) {

        notificationCreationService.create(
                event.employeeId(),
                "Leave Request Cancelled",
                "Your leave request (#" + event.leaveId()
                        + ") has been cancelled. Reason: "
                        + event.reason() + ".",
                NotificationType.LEAVE_CANCELLED
        );
    }
}