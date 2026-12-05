package com.hrms.payroll.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.hrms.payroll.dto.ApiDtos.EmployeeSnapshot;
import com.hrms.payroll.dto.ApiDtos.PayslipResponse;
import com.hrms.payroll.entity.Payslip;
import com.hrms.payroll.entity.PayslipStatus;
import com.hrms.payroll.exception.BusinessException;
import com.hrms.payroll.exception.ResourceNotFoundException;
import com.hrms.payroll.repository.PayslipRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PayslipService {
    private final PayslipRepository payslipRepository;
    private final EmployeeServiceClient employeeServiceClient;
    private final JsonMapper objectMapper;

    public PayslipService(PayslipRepository payslipRepository, EmployeeServiceClient employeeServiceClient,
                          JsonMapper objectMapper) {
        this.payslipRepository = payslipRepository;
        this.employeeServiceClient = employeeServiceClient;
        this.objectMapper = objectMapper;
    }

    public List<PayslipResponse> getMine() {
        EmployeeSnapshot employee = employeeServiceClient.getCurrentEmployee();
        return payslipRepository.findByEmployeeIdAndStatusOrderByPeriodDesc(
                        employee.employeeId(), PayslipStatus.SENT)
                .stream().map(this::toResponse).toList();
    }

    public PayslipResponse getAccessible(Long id) {
        Payslip payslip = findPayslip(id);
        if (!isPayrollAdmin()) {
            EmployeeSnapshot current = employeeServiceClient.getCurrentEmployee();
            if (!current.employeeId().equals(payslip.getEmployeeId())) {
                throw new BusinessException("You are not allowed to access this payslip");
            }
            requirePublished(payslip);
        }
        return toResponse(payslip);
    }

    public Payslip getEntityAccessible(Long id) {
        Payslip payslip = findPayslip(id);
        if (!isPayrollAdmin()) {
            EmployeeSnapshot current = employeeServiceClient.getCurrentEmployee();
            if (!current.employeeId().equals(payslip.getEmployeeId())) {
                throw new BusinessException("You are not allowed to download this payslip");
            }
            requirePublished(payslip);
        }
        return payslip;
    }

    public List<PayslipResponse> getByEmployee(Long employeeId) {
        return payslipRepository.findByEmployeeIdOrderByPeriodDesc(employeeId)
                .stream().map(this::toResponse).toList();
    }

    private void requirePublished(Payslip payslip) {
        if (payslip.getStatus() != PayslipStatus.SENT) {
            throw new ResourceNotFoundException("Payslip is not published");
        }
    }

    private Payslip findPayslip(Long id) {
        return payslipRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payslip not found: " + id));
    }

    private boolean isPayrollAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return false;
        return authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_HR_ADMIN"));
    }

    private PayslipResponse toResponse(Payslip p) {
        JsonNode snapshot;
        try { snapshot = objectMapper.readTree(p.getEmployeeSnapshot()); }
        catch (Exception ex) { throw new BusinessException("Stored employee snapshot is invalid", ex); }
        return new PayslipResponse(p.getId(), p.getPayrollRun().getId(), p.getEmployeeId(), p.getPeriod(),
                p.getCurrency(), p.getBaseSalary(), p.getGrossSalary(), p.getBonuses(),
                p.getDeductions(), p.getAbsenceDeductions(), p.getNetSalary(),
                p.getGeneratedAt(), p.getStatus(), snapshot);
    }
}
