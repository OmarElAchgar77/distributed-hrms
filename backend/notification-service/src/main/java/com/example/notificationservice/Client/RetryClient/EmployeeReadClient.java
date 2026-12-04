package com.example.notificationservice.Client.RetryClient;

import com.example.notificationservice.Client.EmployeeRestClient;
import com.example.notificationservice.dto.EmployeeDTO.EmployeeResponseDto;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.*;
import org.springframework.stereotype.Service;

import java.util.List;
@Service
@RequiredArgsConstructor
public class EmployeeReadClient {

    private final EmployeeRestClient employeeRestClient;

    @Retry(name = "employeeRead")
    public EmployeeResponseDto getCurrentEmployee() {
        return employeeRestClient.getCurrentEmployee();
    }

    @Retry(name = "employeeRead")
    public List<EmployeeResponseDto> getTeam(Long managerId) {
        return employeeRestClient.getTeam(managerId);
    }

    @Retry(name = "employeeRead")
    public List<EmployeeResponseDto> getActiveEmployees() {
        return employeeRestClient.getActiveEmployees();
    }

    @Retry(name = "employeeRead")
    public EmployeeResponseDto getEmployeeById(Long employeeId) {
        return employeeRestClient.getEmployeeById(employeeId);
    }
}