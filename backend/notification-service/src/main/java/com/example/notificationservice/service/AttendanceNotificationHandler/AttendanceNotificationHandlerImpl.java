package com.example.notificationservice.service.AttendanceNotificationHandler;

import com.example.notificationservice.Entity.Enum.NotificationType;
import com.example.notificationservice.Kafka.Event.LeaveEvent.AbsenceRecordedEvent;
import com.example.notificationservice.service.NotificationCreationService.NotificationCreationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AttendanceNotificationHandlerImpl
        implements AttendanceNotificationHandler {

    private final NotificationCreationService notificationCreationService;

    @Override
    public void onAbsenceRecorded(AbsenceRecordedEvent event) {

        String message = "An absence ("
                + event.absenceType()
                + ") has been recorded for "
                + event.absenceDate() + ".";

        notificationCreationService.create(
                event.employeeId(),
                "Absence Recorded",
                message,
                NotificationType.ABSENCE_RECORDED
        );
    }
}