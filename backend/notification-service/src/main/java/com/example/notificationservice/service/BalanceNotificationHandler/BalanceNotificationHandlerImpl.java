package com.example.notificationservice.service.BalanceNotificationHandler;

import com.example.notificationservice.Entity.Enum.NotificationType;
import com.example.notificationservice.Kafka.Event.LeaveEvent.LeaveBalanceUpdatedEvent;
import com.example.notificationservice.service.NotificationCreationService.NotificationCreationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BalanceNotificationHandlerImpl
        implements BalanceNotificationHandler {

    private final NotificationCreationService notificationCreationService;

    @Override
    public void onBalanceUpdated(LeaveBalanceUpdatedEvent event) {

        String message = "Your leave balance ("
                + event.leaveType()
                + ") has changed from "
                + event.previousBalance()
                + " to " + event.newBalance() + " days.";

        notificationCreationService.create(
                event.employeeId(),
                "Leave Balance Updated",
                message,
                NotificationType.BALANCE_UPDATED
        );
    }
}