package com.example.notificationservice.Client;

import com.example.notificationservice.dto.EmployeeDTO.EmployeeResponseDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "EMPLOYEE-SERVICE", url = "${employee.service.url:http://wiremock:8080}")
public interface EmployeeRestClient {

    @GetMapping("/api/employees/me")
    EmployeeResponseDto getCurrentEmployee();

    @GetMapping("/api/employees/actif")
    List<EmployeeResponseDto> getActiveEmployees();

    @GetMapping("/api/employees/{id}/team")
    List<EmployeeResponseDto> getTeam(
            @PathVariable("id") Long managerId
    );

    @GetMapping("/api/employees/{id}")
    EmployeeResponseDto getEmployeeById(
            @PathVariable("id") Long employeeId
    );

    @GetMapping("/api/employees/hr-admins")
    List<EmployeeResponseDto> getHrAdmins();

    @GetMapping("/api/employees/{keycloakId}")
    EmployeeResponseDto getEmployeeByKeycloakId(
            @PathVariable("keycloakId") String keycloakId
    );


}