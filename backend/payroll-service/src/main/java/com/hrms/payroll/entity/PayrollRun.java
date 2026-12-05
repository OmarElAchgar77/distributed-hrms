package com.hrms.payroll.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;

@Entity
@Table(name = "payroll_runs")
public class PayrollRun {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Convert(converter = YearMonthConverter.class)
    @Column(nullable = false, length = 7, unique = true)
    private YearMonth period;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PayrollStatus status = PayrollStatus.DRAFT;

    @Column(name = "employee_count", nullable = false)
    private int employeeCount;

    @Column(name = "total_gross", nullable = false, precision = 18, scale = 2)
    private BigDecimal totalGross = BigDecimal.ZERO;

    @Column(name = "total_bonuses", nullable = false, precision = 18, scale = 2)
    private BigDecimal totalBonuses = BigDecimal.ZERO;

    @Column(name = "total_deductions", nullable = false, precision = 18, scale = 2)
    private BigDecimal totalDeductions = BigDecimal.ZERO;

    @Column(name = "total_absence_deductions", nullable = false, precision = 18, scale = 2)
    private BigDecimal totalAbsenceDeductions = BigDecimal.ZERO;

    @Column(name = "total_net", nullable = false, precision = 18, scale = 2)
    private BigDecimal totalNet = BigDecimal.ZERO;

    @Column(nullable = false, length = 3)
    private String currency = "MAD";

    @Column(name = "created_by", length = 160)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "calculated_at")
    private Instant calculatedAt;

    @Column(name = "validated_at")
    private Instant validatedAt;

    @Column(name = "validated_by", length = 160)
    private String validatedBy;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Version
    private Long version;

    protected PayrollRun() { }

    public PayrollRun(YearMonth period, String createdBy) {
        this.period = period;
        this.createdBy = createdBy;
    }

    @PrePersist
    void onCreate() { createdAt = Instant.now(); }

    public void setCalculationTotals(int count, BigDecimal gross, BigDecimal bonuses,
                                     BigDecimal deductions, BigDecimal absenceDeductions,
                                     BigDecimal net, String currency) {
        this.employeeCount = count;
        this.totalGross = gross;
        this.totalBonuses = bonuses;
        this.totalDeductions = deductions;
        this.totalAbsenceDeductions = absenceDeductions;
        this.totalNet = net;
        this.currency = currency;
        this.calculatedAt = Instant.now();
        this.status = PayrollStatus.CALCULATED;
    }

    public void validateRun(String validator) {
        this.status = PayrollStatus.VALIDATED;
        this.validatedBy = validator;
        this.validatedAt = Instant.now();
    }

    public void publishRun() {
        this.status = PayrollStatus.PUBLISHED;
        this.publishedAt = Instant.now();
    }

    public Long getId() { return id; }
    public YearMonth getPeriod() { return period; }
    public PayrollStatus getStatus() { return status; }
    public int getEmployeeCount() { return employeeCount; }
    public BigDecimal getTotalGross() { return totalGross; }
    public BigDecimal getTotalBonuses() { return totalBonuses; }
    public BigDecimal getTotalDeductions() { return totalDeductions; }
    public BigDecimal getTotalAbsenceDeductions() { return totalAbsenceDeductions; }
    public BigDecimal getTotalNet() { return totalNet; }
    public String getCurrency() { return currency; }
    public String getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getCalculatedAt() { return calculatedAt; }
    public Instant getValidatedAt() { return validatedAt; }
    public String getValidatedBy() { return validatedBy; }
    public Instant getPublishedAt() { return publishedAt; }
}
