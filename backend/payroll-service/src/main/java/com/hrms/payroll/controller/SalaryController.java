package com.hrms.payroll.controller;

import com.hrms.payroll.dto.ApiDtos.*;
import com.hrms.payroll.entity.SalaryStatus;
import com.hrms.payroll.service.SalaryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/salaries")
public class SalaryController {
    private final SalaryService salaryService;

    public SalaryController(SalaryService salaryService) { this.salaryService = salaryService; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SalaryResponse create(@Valid @RequestBody CreateSalaryRequest request) {
        return salaryService.create(request);
    }

    @GetMapping
    public Page<SalaryResponse> list(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return salaryService.list(pageable);
    }

    @GetMapping("/{id}")
    public SalaryResponse get(@PathVariable Long id) { return salaryService.get(id); }

    @GetMapping("/employee/{employeeId}")
    public List<SalaryResponse> getByEmployee(@PathVariable Long employeeId) {
        return salaryService.getByEmployee(employeeId);
    }

    @PutMapping("/{id}")
    public SalaryResponse update(@PathVariable Long id, @Valid @RequestBody UpdateSalaryRequest request) {
        return salaryService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public SalaryResponse changeStatus(@PathVariable Long id, @Valid @RequestBody ChangeSalaryStatusRequest request) {
        return salaryService.changeStatus(id, request.status());
    }
}
