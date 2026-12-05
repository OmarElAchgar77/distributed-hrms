package com.hrms.payroll.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "salary_records")
public class Salary {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "base_salary", nullable = false, precision = 15, scale = 2)
    private BigDecimal baseSalary;

    @Column(nullable = false, length = 3)
    private String currency = "MAD";

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SalaryStatus status = SalaryStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    protected Salary() { }

    public Salary(Long employeeId, BigDecimal baseSalary, String currency, LocalDate startDate, LocalDate endDate) {
        this.employeeId = employeeId;
        this.baseSalary = baseSalary;
        this.currency = currency;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = SalaryStatus.ACTIVE;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getEmployeeId() { return employeeId; }
    public BigDecimal getBaseSalary() { return baseSalary; }
    public String getCurrency() { return currency; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public SalaryStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setBaseSalary(BigDecimal value) { baseSalary = value; }
    public void setCurrency(String value) { currency = value; }
    public void setStartDate(LocalDate value) { startDate = value; }
    public void setEndDate(LocalDate value) { endDate = value; }
    public void setStatus(SalaryStatus value) { status = value; }
}
