package com.example.leaveservice.Client.CircuitBreakerFallBack;


import com.example.leaveservice.Client.RetryClient.EmployeeReadClient;
import com.example.leaveservice.Exceptions.ServiceUnavailableException.ServiceUnavailableException;
import com.example.leaveservice.dto.EmployeeDTO.EmployeeResponseDto;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeClientService {

    private final EmployeeReadClient employeeReadClient;

    @Cacheable(
            value = "current-employees",
            key = "T(org.springframework.security.core.context.SecurityContextHolder).getContext().getAuthentication().getName()"
    )
    @CircuitBreaker(
            name = "employeeService",
            fallbackMethod = "employeeFallback"
    )
    public EmployeeResponseDto getCurrentEmployee() {
        return employeeReadClient.getCurrentEmployee();
    }

    @Cacheable(value = "employee-teams", key = "#managerId")
    @CircuitBreaker(
            name = "employeeService",
            fallbackMethod = "teamFallback"
    )
    public List<EmployeeResponseDto> getTeam(Long managerId) {
        return employeeReadClient.getTeam(managerId);
    }

    @Cacheable(value = "active-employees", key = "'all'")
    @CircuitBreaker(
            name = "employeeService",
            fallbackMethod = "activeEmployeesFallback"
    )
    public   List<EmployeeResponseDto> getActiveEmployees(){
        return  employeeReadClient.getActiveEmployees();
    }

    private EmployeeResponseDto employeeFallback(Throwable ex) {
        log.error("Erreur réelle dans employeeFallback : ", ex); // <-- Affiche la vraie stacktrace !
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

}