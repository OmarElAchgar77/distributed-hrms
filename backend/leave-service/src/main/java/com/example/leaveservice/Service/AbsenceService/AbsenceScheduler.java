package com.example.leaveservice.Service.AbsenceService;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

@Component
@RequiredArgsConstructor
public class AbsenceScheduler {

    private final AbsenceService absenceService;

    @Scheduled(
            cron = "0 0 1 * * *",
            zone = "Africa/Casablanca"
    )
    public void detectDailyAbsences() {

        LocalDate yesterday = LocalDate.now(
                ZoneId.of("Africa/Casablanca")
        ).minusDays(1);

        absenceService.detectAbsences(yesterday);
    }
}