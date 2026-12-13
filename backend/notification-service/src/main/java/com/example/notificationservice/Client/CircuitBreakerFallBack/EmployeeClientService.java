package com.example.notificationservice.Client.CircuitBreakerFallBack;


import com.example.notificationservice.Client.RetryClient.EmployeeReadClient;
import com.example.notificationservice.Exceptions.ServiceUnavailableException.ServiceUnavailableException;
import com.example.notificationservice.dto.EmployeeDTO.EmployeeResponseDto;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeClientService {

    private final EmployeeReadClient employeeReadClient;

    @CircuitBreaker(
            name = "employeeService",
            fallbackMethod = "employeeFallback"
    )
    public EmployeeResponseDto getCurrentEmployee() {
        return employeeReadClient.getCurrentEmployee();
    }

    @CircuitBreaker(
            name = "employeeService",
            fallbackMethod = "teamFallback"
    )
    public List<EmployeeResponseDto> getTeam(Long managerId) {
        return employeeReadClient.getTeam(managerId);
    }

    @CircuitBreaker(
            name = "employeeService",
            fallbackMethod = "activeEmployeesFallback"
    )
    public   List<EmployeeResponseDto> getActiveEmployees(){
        return  employeeReadClient.getActiveEmployees();
    }

    @CircuitBreaker(
            name = "employeeService",
            fallbackMethod = "activeEmployeesFallback"
    )
    public  EmployeeResponseDto getEmployeeById(Long employeeId){return  employeeReadClient.getEmployeeById(employeeId);}

    @CircuitBreaker(
            name = "employeeService",
            fallbackMethod = "hrAdminsFallback"
    )
    public  List<EmployeeResponseDto> getHrAdmins(){
        return  employeeReadClient.getHrAdmins();
    }

    @CircuitBreaker(
            name = "employeeService",
            fallbackMethod = "employeeFallback"
    )
    public EmployeeResponseDto getEmployeeByKeycloakId(String keycloakId) {
        return employeeReadClient.getEmployeeByKeycloakId(keycloakId);
    }

    private EmployeeResponseDto employeeFallback(Throwable ex) {

        log.error("Employee call failed", ex);
        throw new ServiceUnavailableException(
                "Employee Service is temporarily unavailable"
        );
    }

    private List<EmployeeResponseDto> teamFallback(
            Long managerId, Throwable ex) {
        throw new ServiceUnavailableException(
                "Unable to retrieve team information"
        );
    }

    private List<EmployeeResponseDto> activeEmployeesFallback(Throwable ex) {
        throw new ServiceUnavailableException(
                "Unable to retrieve active employees"
        );
    }
    private List<EmployeeResponseDto> hrAdminsFallback(Throwable ex) {
        log.error("getHrAdmins failed", ex);
        throw new ServiceUnavailableException(
                "Unable to retrieve HR admins"
        );
    }

}