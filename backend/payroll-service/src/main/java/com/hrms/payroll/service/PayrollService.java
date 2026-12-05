package com.hrms.payroll.service;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import com.hrms.payroll.dto.ApiDtos.*;
import com.hrms.payroll.entity.*;
import com.hrms.payroll.event.PayrollEventPublisher;
import com.hrms.payroll.exception.BusinessException;
import com.hrms.payroll.exception.ResourceConflictException;
import com.hrms.payroll.exception.ResourceNotFoundException;
import com.hrms.payroll.repository.PayrollRunRepository;
import com.hrms.payroll.repository.PayslipRepository;
import com.hrms.payroll.repository.SalaryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@Transactional
public class PayrollService {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private final PayrollRunRepository payrollRepository;
    private final SalaryRepository salaryRepository;
    private final PayslipRepository payslipRepository;
    private final EmployeeServiceClient employeeServiceClient;
    private final PayrollAbsenceService payrollAbsenceService;
    private final PayrollEventPublisher eventPublisher;
    private final JsonMapper objectMapper;

    public PayrollService(PayrollRunRepository payrollRepository, SalaryRepository salaryRepository,
                          PayslipRepository payslipRepository, EmployeeServiceClient employeeServiceClient,
                          PayrollAbsenceService payrollAbsenceService,
                          PayrollEventPublisher eventPublisher, JsonMapper objectMapper) {
        this.payrollRepository = payrollRepository;
        this.salaryRepository = salaryRepository;
        this.payslipRepository = payslipRepository;
        this.employeeServiceClient = employeeServiceClient;
        this.payrollAbsenceService = payrollAbsenceService;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
    }

    public PayrollResponse create(CreatePayrollRequest request) {
        if (payrollRepository.existsByPeriod(request.period())) {
            throw new ResourceConflictException("A payroll run already exists for " + request.period());
        }
        LocalDate periodStart = request.period().atDay(1);
        LocalDate periodEnd = request.period().atEndOfMonth();
        int employeeCount = (int) salaryRepository.findApplicable(
                        SalaryStatus.ACTIVE, periodStart, periodEnd).stream()
                .map(Salary::getEmployeeId).distinct().count();

        PayrollRun run = payrollRepository.save(new PayrollRun(request.period(), currentActor()));
        eventPublisher.publish("PayrollRunStarted", run.getId(), Map.of(
                "payrollRunId", run.getId(),
                "period", run.getPeriod().toString(),
                "startedAt", run.getCreatedAt(),
                "employeeCount", employeeCount));
        return toResponse(run);
    }

    @Transactional(readOnly = true)
    public Page<PayrollResponse> list(Pageable pageable) {
        return payrollRepository.findAll(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public PayrollResponse get(Long id) { return toResponse(findPayroll(id)); }

    public PayrollResponse calculate(Long id, CalculatePayrollRequest request) {
        PayrollRun run = findPayroll(id);
        requireStatus(run, PayrollStatus.DRAFT, "Only a DRAFT payroll can be calculated");
        YearMonth period = run.getPeriod();
        LocalDate periodStart = period.atDay(1);
        LocalDate periodEnd = period.atEndOfMonth();

        List<Salary> applicable = salaryRepository.findApplicable(
                SalaryStatus.ACTIVE, periodStart, periodEnd);
        if (applicable.isEmpty()) {
            throw new BusinessException("No active salary records apply to " + period);
        }

        Map<Long, List<Salary>> salariesByEmployee = new LinkedHashMap<>();
        for (Salary salary : applicable) {
            salariesByEmployee.computeIfAbsent(salary.getEmployeeId(), ignored -> new ArrayList<>()).add(salary);
        }

        Map<Long, PayrollAdjustment> adjustments = new HashMap<>();
        if (request != null && request.adjustments() != null) {
            for (PayrollAdjustment adjustment : request.adjustments()) {
                if (adjustment == null || adjustment.employeeId() == null || adjustment.employeeId() <= 0) {
                    throw new BusinessException("Each payroll adjustment must include a valid employeeId");
                }
                if (adjustment.bonus() != null && adjustment.bonus().signum() < 0) {
                    throw new BusinessException("Payroll bonuses cannot be negative");
                }
                if (adjustment.deductions() != null && adjustment.deductions().signum() < 0) {
                    throw new BusinessException("Payroll deductions cannot be negative");
                }
                if (adjustments.putIfAbsent(adjustment.employeeId(), adjustment) != null) {
                    throw new BusinessException("Duplicate payroll adjustment for employee " + adjustment.employeeId());
                }
            }
        }

        List<Payslip> slips = new ArrayList<>();
        BigDecimal totalGross = ZERO;
        BigDecimal totalBonuses = ZERO;
        BigDecimal totalDeductions = ZERO;
        BigDecimal totalAbsenceDeductions = ZERO;
        BigDecimal totalNet = ZERO;
        String payrollCurrency = null;
        Set<Long> processedEmployeeIds = new HashSet<>();

        for (Map.Entry<Long, List<Salary>> employeeSalaryEntry : salariesByEmployee.entrySet()) {
            Long employeeId = employeeSalaryEntry.getKey();
            List<Salary> employeeSalaries = employeeSalaryEntry.getValue();
            ensureNoOverlappingSalarySlices(employeeId, employeeSalaries, periodStart, periodEnd);
            EmployeeSnapshot employee = employeeServiceClient.getEmployee(employeeId);
            if (!employee.active()) {
                continue;
            }
            processedEmployeeIds.add(employeeId);

            String employeeCurrency = employeeSalaries.get(0).getCurrency();
            for (Salary salaryRecord : employeeSalaries) {
                if (!employeeCurrency.equals(salaryRecord.getCurrency())) {
                    throw new BusinessException("One employee cannot have salary records in different currencies: "
                            + employeeId);
                }
            }
            if (payrollCurrency == null) {
                payrollCurrency = employeeCurrency;
            } else if (!payrollCurrency.equals(employeeCurrency)) {
                throw new BusinessException("A payroll run cannot mix currencies; found "
                        + payrollCurrency + " and " + employeeCurrency);
            }

            PayrollAdjustment adjustment = adjustments.get(employeeId);
            BigDecimal bonus = amount(adjustment == null ? null : adjustment.bonus());
            BigDecimal deduction = amount(adjustment == null ? null : adjustment.deductions());
            BigDecimal proratedBase = ZERO;
            BigDecimal absence = ZERO;

            // Each active Salary record applies only within its own effective date range.
            // This supports a salary change during a month without losing the prior slice.
            for (Salary salaryRecord : employeeSalaries) {
                proratedBase = proratedBase.add(prorate(salaryRecord, periodStart, periodEnd));

                LocalDate salaryEffectiveStart = salaryRecord.getStartDate().isAfter(periodStart)
                        ? salaryRecord.getStartDate() : periodStart;
                LocalDate salaryEffectiveEnd = salaryRecord.getEndDate() == null
                        || salaryRecord.getEndDate().isAfter(periodEnd) ? periodEnd : salaryRecord.getEndDate();
                int unpaidAbsenceDays = salaryEffectiveEnd.isBefore(salaryEffectiveStart) ? 0
                        : payrollAbsenceService.getUnpaidCalendarDays(
                                employeeId, salaryEffectiveStart, salaryEffectiveEnd);
                BigDecimal absenceDailyRate = salaryRecord.getBaseSalary()
                        .divide(BigDecimal.valueOf(period.lengthOfMonth()), 8, RoundingMode.HALF_UP);
                absence = absence.add(absenceDailyRate.multiply(BigDecimal.valueOf(unpaidAbsenceDays)));
            }
            proratedBase = proratedBase.setScale(2, RoundingMode.HALF_UP);
            absence = absence.setScale(2, RoundingMode.HALF_UP);

            BigDecimal gross = proratedBase.add(bonus).setScale(2, RoundingMode.HALF_UP);
            BigDecimal net = gross.subtract(deduction).subtract(absence).setScale(2, RoundingMode.HALF_UP);
            if (net.signum() < 0) {
                throw new BusinessException("Calculated net salary is negative for employee " + employeeId);
            }

            String snapshot;
            try {
                snapshot = objectMapper.writeValueAsString(employee);
            } catch (JacksonException ex) {
                throw new BusinessException("Could not create employee snapshot for "
                        + employeeId, ex);
            }

            slips.add(new Payslip(run, employeeId, period, employeeCurrency,
                    proratedBase, gross, bonus, deduction, absence, net,
                    PayslipStatus.GENERATED, snapshot));

            totalGross = totalGross.add(gross);
            totalBonuses = totalBonuses.add(bonus);
            totalDeductions = totalDeductions.add(deduction);
            totalAbsenceDeductions = totalAbsenceDeductions.add(absence);
            totalNet = totalNet.add(net);
        }

        if (!processedEmployeeIds.containsAll(adjustments.keySet())) {
            Set<Long> unmatched = new HashSet<>(adjustments.keySet());
            unmatched.removeAll(processedEmployeeIds);
            throw new BusinessException("Payroll adjustments reference employees not included in this run: " + unmatched);
        }
        if (slips.isEmpty()) {
            throw new BusinessException("No active employees with applicable salaries were found for " + period);
        }

        List<Payslip> savedSlips = payslipRepository.saveAll(slips);
        for (Payslip slip : savedSlips) {
            eventPublisher.publish("PayslipGenerated", slip.getId(), Map.of(
                    "payslipId", slip.getId(),
                    "employeeId", slip.getEmployeeId(),
                    "payrollRunId", run.getId(),
                    "period", slip.getPeriod().toString(),
                    "grossSalary", slip.getGrossSalary(),
                    "deductions", slip.getDeductions().add(slip.getAbsenceDeductions()),
                    "absenceDeductions", slip.getAbsenceDeductions(),
                    "netSalary", slip.getNetSalary(),
                    "generatedAt", slip.getGeneratedAt()));
        }

        run.setCalculationTotals(slips.size(), totalGross, totalBonuses, totalDeductions,
                totalAbsenceDeductions, totalNet, payrollCurrency == null ? "MAD" : payrollCurrency);
        PayrollRun saved = payrollRepository.save(run);

        eventPublisher.publish("PayrollCalculated", saved.getId(), Map.of(
                "payrollRunId", saved.getId(),
                "period", period.toString(),
                "employeeCount", saved.getEmployeeCount(),
                "totalGrossSalary", saved.getTotalGross(),
                "totalDeductions", saved.getTotalDeductions().add(saved.getTotalAbsenceDeductions()),
                "totalNetSalary", saved.getTotalNet()));
        return toResponse(saved);
    }

    public PayrollResponse validate(Long id) {
        PayrollRun run = findPayroll(id);
        requireStatus(run, PayrollStatus.CALCULATED, "Only a CALCULATED payroll can be validated");
        if (run.getEmployeeCount() <= 0 || run.getTotalNet().signum() < 0) {
            throw new BusinessException("Payroll validation failed: invalid employee count or net total");
        }
        run.validateRun(currentActor());
        payslipRepository.validateAllForPayroll(run.getId());
        PayrollRun saved = payrollRepository.save(run);
        eventPublisher.publish("PayrollValidated", saved.getId(), Map.of(
                "payrollRunId", saved.getId(),
                "validatedBy", saved.getValidatedBy(),
                "validatedAt", saved.getValidatedAt()));
        return toResponse(saved);
    }

    public PayrollResponse publish(Long id) {
        PayrollRun run = findPayroll(id);
        requireStatus(run, PayrollStatus.VALIDATED, "Only a VALIDATED payroll can be published");
        run.publishRun();
        PayrollRun saved = payrollRepository.save(run);

        List<Payslip> slips = payslipRepository.findByPayrollRun_IdOrderByEmployeeIdAsc(saved.getId());
        payslipRepository.sendAllForPayroll(saved.getId());
        for (Payslip slip : slips) {
            eventPublisher.publish("PayslipPublished", slip.getId(), Map.of(
                    "payslipId", slip.getId(),
                    "employeeId", slip.getEmployeeId(),
                    "period", slip.getPeriod().toString(),
                    "publishedAt", saved.getPublishedAt()));
        }

        eventPublisher.publish("PayrollPublished", saved.getId(), Map.of(
                "payrollRunId", saved.getId(),
                "period", saved.getPeriod().toString(),
                "publishedAt", saved.getPublishedAt()));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<PayrollEmployeeResponse> getEmployees(Long payrollId) {
        findPayroll(payrollId);
        return payslipRepository.findByPayrollRun_IdOrderByEmployeeIdAsc(payrollId).stream().map(p -> {
            EmployeeSnapshot e = readSnapshot(p.getEmployeeSnapshot());
            return new PayrollEmployeeResponse(p.getEmployeeId(), e.matricule(), e.fullName(),
                    p.getNetSalary(), p.getCurrency(), p.getId(), p.getStatus());
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<Payslip> findPayslipsForEmployee(Long employeeId) {
        return payslipRepository.findByEmployeeIdOrderByPeriodDesc(employeeId);
    }

    private EmployeeSnapshot readSnapshot(String snapshot) {
        try { return objectMapper.readValue(snapshot, EmployeeSnapshot.class); }
        catch (JacksonException ex) { throw new BusinessException("Stored employee snapshot is invalid", ex); }
    }

    private void ensureNoOverlappingSalarySlices(Long employeeId, List<Salary> salaries,
                                                  LocalDate periodStart, LocalDate periodEnd) {
        List<Salary> ordered = salaries.stream()
                .sorted(Comparator.comparing(Salary::getStartDate))
                .toList();
        LocalDate previousEffectiveEnd = null;
        for (Salary salary : ordered) {
            LocalDate effectiveStart = salary.getStartDate().isAfter(periodStart)
                    ? salary.getStartDate() : periodStart;
            LocalDate salaryEnd = salary.getEndDate() == null || salary.getEndDate().isAfter(periodEnd)
                    ? periodEnd : salary.getEndDate();
            if (previousEffectiveEnd != null && !effectiveStart.isAfter(previousEffectiveEnd)) {
                throw new BusinessException("Overlapping active salary records detected for employee " + employeeId);
            }
            previousEffectiveEnd = salaryEnd;
        }
    }

    private BigDecimal prorate(Salary salary, LocalDate periodStart, LocalDate periodEnd) {
        LocalDate activeStart = salary.getStartDate().isAfter(periodStart) ? salary.getStartDate() : periodStart;
        LocalDate effectiveEnd = salary.getEndDate() == null || salary.getEndDate().isAfter(periodEnd)
                ? periodEnd : salary.getEndDate();
        long eligibleDays = ChronoUnit.DAYS.between(activeStart, effectiveEnd) + 1;
        long periodDays = ChronoUnit.DAYS.between(periodStart, periodEnd) + 1;
        if (eligibleDays <= 0) return ZERO;
        return salary.getBaseSalary().multiply(BigDecimal.valueOf(eligibleDays))
                .divide(BigDecimal.valueOf(periodDays), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal amount(BigDecimal value) {
        return value == null ? ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }

    private PayrollRun findPayroll(Long id) {
        return payrollRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll run not found: " + id));
    }

    private void requireStatus(PayrollRun run, PayrollStatus expected, String message) {
        if (run.getStatus() != expected) throw new BusinessException(message + " (current status: " + run.getStatus() + ")");
    }

    private String currentActor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ? "system" : auth.getName();
    }

    private PayrollResponse toResponse(PayrollRun p) {
        return new PayrollResponse(p.getId(), p.getPeriod(), p.getStatus(), p.getEmployeeCount(),
                p.getTotalGross(), p.getTotalBonuses(), p.getTotalDeductions(),
                p.getTotalAbsenceDeductions(), p.getTotalNet(), p.getCurrency(),
                p.getCreatedBy(), p.getCreatedAt(), p.getCalculatedAt(),
                p.getValidatedBy(), p.getValidatedAt(), p.getPublishedAt());
    }
}
