package com.hrms.employee.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
            "service", "employee-service",
            "status", "UP"
        );
    }
}
