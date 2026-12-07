package com.hrms.payroll.dto;

import tools.jackson.databind.JsonNode;
import com.hrms.payroll.entity.PayrollStatus;
import com.hrms.payroll.entity.PayslipStatus;
import com.hrms.payroll.entity.SalaryStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public final class ApiDtos {
    private ApiDtos() { }

    public record CreateSalaryRequest(
            @NotNull Long employeeId,
            @NotNull @DecimalMin("0.01") BigDecimal baseSalary,
            @NotNull LocalDate startDate,
            LocalDate endDate,
            String currency) { }

    public record UpdateSalaryRequest(
            @NotNull @DecimalMin("0.01") BigDecimal baseSalary,
            @NotNull LocalDate startDate,
            LocalDate endDate,
            String currency) { }

    public record ChangeSalaryStatusRequest(@NotNull SalaryStatus status) { }

    public record SalaryResponse(
            Long id, Long employeeId, BigDecimal baseSalary, String currency,
            LocalDate startDate, LocalDate endDate, SalaryStatus status,
            Instant createdAt, Instant updatedAt) { }

    public record CreatePayrollRequest(@NotNull YearMonth period) { }

    public record PayrollAdjustment(
            @NotNull @Positive Long employeeId,
            @DecimalMin("0.00") BigDecimal bonus,
            @DecimalMin("0.00") BigDecimal deductions) { }

    public record CalculatePayrollRequest(List<@Valid PayrollAdjustment> adjustments) { }

    public record PayrollResponse(
            Long id, YearMonth period, PayrollStatus status, int employeeCount,
            BigDecimal totalGross, BigDecimal totalBonuses, BigDecimal totalDeductions,
            BigDecimal totalAbsenceDeductions, BigDecimal totalNet, String currency,
            String createdBy, Instant createdAt, Instant calculatedAt,
            String validatedBy, Instant validatedAt, Instant publishedAt) { }

    public record EmployeeSnapshot(
            Long employeeId, String matricule, String firstName, String lastName,
            String fullName, String email, String departmentName, String positionName,
            boolean active) { }

    public record PayrollEmployeeResponse(
            Long employeeId, String matricule, String fullName, BigDecimal netSalary,
            String currency, Long payslipId, PayslipStatus payslipStatus) { }

    public record PayslipResponse(
            Long id, Long payrollRunId, Long employeeId, YearMonth period, String currency,
            BigDecimal baseSalary, BigDecimal grossSalary, BigDecimal bonuses,
            BigDecimal deductions, BigDecimal absenceDeductions, BigDecimal netSalary,
            Instant generatedAt, PayslipStatus status, JsonNode employeeSnapshot) { }

    public record ApiError(
            Instant timestamp,
            int status,
            String code,
            String message,
            String path,
            List<FieldViolation> validationErrors) { }

    public record FieldViolation(String field, String message) { }
}
