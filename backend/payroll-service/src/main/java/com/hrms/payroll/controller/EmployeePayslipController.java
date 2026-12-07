package com.hrms.payroll.controller;

import com.hrms.payroll.dto.ApiDtos.PayslipResponse;
import com.hrms.payroll.service.PayslipService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class EmployeePayslipController {
    private final PayslipService payslipService;

    public EmployeePayslipController(PayslipService payslipService) { this.payslipService = payslipService; }

    @GetMapping("/api/employees/{employeeId}/payslips")
    public List<PayslipResponse> getByEmployee(@PathVariable Long employeeId) {
        return payslipService.getByEmployee(employeeId);
    }
}
