package com.hrms.payroll.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;

@Entity
@Table(name = "payslips", uniqueConstraints = @UniqueConstraint(name = "uk_payslip_payroll_employee", columnNames = {"payroll_run_id", "employee_id"}))
public class Payslip {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payroll_run_id", nullable = false)
    private PayrollRun payrollRun;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Convert(converter = YearMonthConverter.class)
    @Column(nullable = false, length = 7)
    private YearMonth period;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "base_salary", nullable = false, precision = 15, scale = 2)
    private BigDecimal baseSalary;

    @Column(name = "gross_salary", nullable = false, precision = 15, scale = 2)
    private BigDecimal grossSalary;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal bonuses;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal deductions;

    @Column(name = "absence_deductions", nullable = false, precision = 15, scale = 2)
    private BigDecimal absenceDeductions;

    @Column(name = "net_salary", nullable = false, precision = 15, scale = 2)
    private BigDecimal netSalary;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PayslipStatus status;

    @Column(name = "employee_snapshot", nullable = false, columnDefinition = "TEXT")
    private String employeeSnapshot;

    protected Payslip() { }

    public Payslip(PayrollRun payrollRun, Long employeeId, YearMonth period, String currency,
                   BigDecimal baseSalary, BigDecimal grossSalary, BigDecimal bonuses,
                   BigDecimal deductions, BigDecimal absenceDeductions, BigDecimal netSalary,
                   PayslipStatus status, String employeeSnapshot) {
        this.payrollRun = payrollRun;
        this.employeeId = employeeId;
        this.period = period;
        this.currency = currency;
        this.baseSalary = baseSalary;
        this.grossSalary = grossSalary;
        this.bonuses = bonuses;
        this.deductions = deductions;
        this.absenceDeductions = absenceDeductions;
        this.netSalary = netSalary;
        this.status = status;
        this.employeeSnapshot = employeeSnapshot;
    }

    @PrePersist
    void onCreate() { generatedAt = Instant.now(); }

    public void markSent() { this.status = PayslipStatus.SENT; }

    public Long getId() { return id; }
    public PayrollRun getPayrollRun() { return payrollRun; }
    public Long getEmployeeId() { return employeeId; }
    public YearMonth getPeriod() { return period; }
    public String getCurrency() { return currency; }
    public BigDecimal getBaseSalary() { return baseSalary; }
    public BigDecimal getGrossSalary() { return grossSalary; }
    public BigDecimal getBonuses() { return bonuses; }
    public BigDecimal getDeductions() { return deductions; }
    public BigDecimal getAbsenceDeductions() { return absenceDeductions; }
    public BigDecimal getNetSalary() { return netSalary; }
    public Instant getGeneratedAt() { return generatedAt; }
    public PayslipStatus getStatus() { return status; }
    public String getEmployeeSnapshot() { return employeeSnapshot; }
}
