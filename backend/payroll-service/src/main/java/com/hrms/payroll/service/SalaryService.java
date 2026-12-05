package com.hrms.payroll.service;

import com.hrms.payroll.dto.ApiDtos.CreateSalaryRequest;
import com.hrms.payroll.dto.ApiDtos.EmployeeSnapshot;
import com.hrms.payroll.dto.ApiDtos.SalaryResponse;
import com.hrms.payroll.dto.ApiDtos.UpdateSalaryRequest;
import com.hrms.payroll.entity.Salary;
import com.hrms.payroll.entity.SalaryStatus;
import com.hrms.payroll.event.PayrollEventPublisher;
import com.hrms.payroll.exception.BusinessException;
import com.hrms.payroll.exception.ResourceConflictException;
import com.hrms.payroll.exception.ResourceNotFoundException;
import com.hrms.payroll.repository.SalaryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class SalaryService {
    private final SalaryRepository salaryRepository;
    private final EmployeeServiceClient employeeServiceClient;
    private final PayrollEventPublisher eventPublisher;

    public SalaryService(SalaryRepository salaryRepository, EmployeeServiceClient employeeServiceClient,
                         PayrollEventPublisher eventPublisher) {
        this.salaryRepository = salaryRepository;
        this.employeeServiceClient = employeeServiceClient;
        this.eventPublisher = eventPublisher;
    }

    public SalaryResponse create(CreateSalaryRequest request) {
        validateDates(request.startDate(), request.endDate());
        var employee = employeeServiceClient.getEmployee(request.employeeId());
        if (!employee.active()) throw new BusinessException("Cannot create a salary for an inactive employee");
        ensureNoOverlappingSalary(request.employeeId(), request.startDate(), request.endDate(), null);
        String currency = normalizeCurrency(request.currency());
        Salary salary = salaryRepository.save(new Salary(request.employeeId(), money(request.baseSalary()), currency,
                request.startDate(), request.endDate()));
        eventPublisher.publish("SalaryCreated", salary.getId(), salaryData(salary));
        return toResponse(salary);
    }

    @Transactional(readOnly = true)
    public Page<SalaryResponse> list(Pageable pageable) {
        return salaryRepository.findAll(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public SalaryResponse get(Long id) {
        return toResponse(findSalary(id));
    }

    @Transactional(readOnly = true)
    public List<SalaryResponse> getByEmployee(Long employeeId) {
        if (!isHrAdmin()) {
            EmployeeSnapshot current = employeeServiceClient.getCurrentEmployee();
            if (!current.employeeId().equals(employeeId)) {
                throw new AccessDeniedException("You are not allowed to view another employee's salary");
            }
        }
        return salaryRepository.findByEmployeeId(employeeId).stream().map(this::toResponse).toList();
    }

    private boolean isHrAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return false;
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_HR_ADMIN"));
    }

    /**
     * PUT creates a new effective-dated salary slice. The old row is retained
     * and closed the day before the new salary starts, preserving prior payroll inputs.
     * The returned response contains the newly-created salary record ID.
     */
    public SalaryResponse update(Long id, UpdateSalaryRequest request) {
        Salary previous = findSalary(id);
        if (previous.getStatus() != SalaryStatus.ACTIVE) {
            throw new BusinessException("Only an ACTIVE salary record can be changed to a new effective salary slice");
        }
        validateDates(request.startDate(), request.endDate());
        if (!request.startDate().isAfter(previous.getStartDate())) {
            throw new BusinessException("Salary update startDate must be after the existing salary startDate; historical periods are immutable");
        }

        ensureNoOverlappingSalary(previous.getEmployeeId(), request.startDate(), request.endDate(), id);
        BigDecimal previousBaseSalary = previous.getBaseSalary();
        LocalDate dayBeforeNewSalary = request.startDate().minusDays(1);
        if (previous.getEndDate() == null || previous.getEndDate().isAfter(dayBeforeNewSalary)) {
            previous.setEndDate(dayBeforeNewSalary);
            salaryRepository.save(previous);
        }

        String currency = request.currency() == null || request.currency().isBlank()
                ? previous.getCurrency() : normalizeCurrency(request.currency());
        Salary successor = salaryRepository.save(new Salary(previous.getEmployeeId(),
                money(request.baseSalary()), currency, request.startDate(), request.endDate()));

        Map<String, Object> event = new HashMap<>();
        event.put("salaryId", successor.getId());
        event.put("previousSalaryId", previous.getId());
        event.put("employeeId", successor.getEmployeeId());
        event.put("previousBaseSalary", previousBaseSalary);
        event.put("newBaseSalary", successor.getBaseSalary());
        event.put("effectiveDate", successor.getStartDate());
        eventPublisher.publish("SalaryUpdated", successor.getId(), event);
        return toResponse(successor);
    }

    public SalaryResponse changeStatus(Long id, SalaryStatus status) {
        Salary salary = findSalary(id);
        if (status == SalaryStatus.ACTIVE && salary.getStatus() != SalaryStatus.ACTIVE) {
            ensureNoOverlappingSalary(salary.getEmployeeId(), salary.getStartDate(), salary.getEndDate(), id);
        }
        salary.setStatus(status);
        Salary saved = salaryRepository.save(salary);
        Map<String, Object> data = new HashMap<>(salaryData(saved));
        data.put("status", saved.getStatus().name());
        eventPublisher.publish("SalaryStatusChanged", saved.getId(), data);
        return toResponse(saved);
    }

    private Salary findSalary(Long id) {
        return salaryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Salary record not found: " + id));
    }

    private void ensureNoOverlappingSalary(Long employeeId, LocalDate start, LocalDate end, Long excludedId) {
        LocalDate candidateEnd = end == null ? LocalDate.MAX : end;
        boolean overlap = salaryRepository.findByEmployeeId(employeeId).stream()
                .filter(existing -> existing.getStatus() == SalaryStatus.ACTIVE)
                .filter(existing -> excludedId == null || !existing.getId().equals(excludedId))
                .anyMatch(existing -> {
                    LocalDate existingEnd = existing.getEndDate() == null ? LocalDate.MAX : existing.getEndDate();
                    return !start.isAfter(existingEnd) && !candidateEnd.isBefore(existing.getStartDate());
                });
        if (overlap) throw new ResourceConflictException(
                "An active salary record already overlaps this date range for the employee");
    }

    private void validateDates(LocalDate start, LocalDate end) {
        if (end != null && end.isBefore(start)) throw new BusinessException("endDate must be on or after startDate");
    }

    private String normalizeCurrency(String currency) {
        String value = currency == null || currency.isBlank() ? "MAD" : currency.trim().toUpperCase();
        if (!value.matches("[A-Z]{3}")) throw new BusinessException("currency must be a 3-letter ISO code");
        return value;
    }

    private BigDecimal money(BigDecimal value) { return value.setScale(2, RoundingMode.HALF_UP); }

    private SalaryResponse toResponse(Salary s) {
        return new SalaryResponse(s.getId(), s.getEmployeeId(), s.getBaseSalary(), s.getCurrency(),
                s.getStartDate(), s.getEndDate(), s.getStatus(), s.getCreatedAt(), s.getUpdatedAt());
    }

    private Map<String, Object> salaryData(Salary s) {
        Map<String, Object> data = new HashMap<>();
        data.put("salaryId", s.getId());
        data.put("employeeId", s.getEmployeeId());
        data.put("baseSalary", s.getBaseSalary());
        data.put("currency", s.getCurrency());
        data.put("startDate", s.getStartDate());
        data.put("endDate", s.getEndDate());
        data.put("status", s.getStatus().name());
        return data;
    }
}
