package com.example.leaveservice.Client;

import com.example.leaveservice.dto.EmployeeDTO.EmployeeResponseDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;



@FeignClient(name = "EMPLOYEE-SERVICE", url = "${employee.service.url:http://localhost:8086}")
public interface EmployeeRestClient {

    @GetMapping("/api/employees/me")
    EmployeeResponseDto getCurrentEmployee();

}