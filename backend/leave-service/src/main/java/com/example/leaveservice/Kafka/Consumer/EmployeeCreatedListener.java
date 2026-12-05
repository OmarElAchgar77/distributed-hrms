package com.example.leaveservice.Kafka.Consumer;

import com.example.leaveservice.Service.LeaveBalanceService.LeaveBalanceService;
import com.example.leaveservice.dto.EmployeeDTO.EmployeeCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class EmployeeCreatedListener {

    private final LeaveBalanceService leaveBalanceService;

    @KafkaListener(
            topics = "employee.created",
            groupId = "leave-service-group"
    )
    public void handleEmployeeCreated(EmployeeCreatedEvent event) {

        log.info("Received EmployeeCreated event for employee: {}",
                event.employeeId());

        leaveBalanceService.initializeBalance(event.employeeId());
    }
}