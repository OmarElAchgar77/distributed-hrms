package com.hrms.payroll.controller;

import com.hrms.payroll.dto.ApiDtos.*;
import com.hrms.payroll.service.PayrollService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payrolls")
public class PayrollController {
    private final PayrollService payrollService;

    public PayrollController(PayrollService payrollService) { this.payrollService = payrollService; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PayrollResponse create(@Valid @RequestBody CreatePayrollRequest request) {
        return payrollService.create(request);
    }

    @GetMapping
    public Page<PayrollResponse> list(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return payrollService.list(pageable);
    }

    @GetMapping("/{id}")
    public PayrollResponse get(@PathVariable Long id) { return payrollService.get(id); }

    @PostMapping("/{id}/calculate")
    public PayrollResponse calculate(@PathVariable Long id,
                                     @Valid @RequestBody(required = false) CalculatePayrollRequest request) {
        return payrollService.calculate(id, request);
    }

    @PostMapping("/{id}/validate")
    public PayrollResponse validate(@PathVariable Long id) { return payrollService.validate(id); }

    @PostMapping("/{id}/publish")
    public PayrollResponse publish(@PathVariable Long id) { return payrollService.publish(id); }

    @GetMapping("/{id}/employees")
    public List<PayrollEmployeeResponse> employees(@PathVariable Long id) {
        return payrollService.getEmployees(id);
    }
}
