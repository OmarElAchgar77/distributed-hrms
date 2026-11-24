package com.example.leaveservice.Service.LeaveBalanceService;

import com.example.leaveservice.Client.CircuitBreakerFallBack.EmployeeClientService;
import com.example.leaveservice.Client.EmployeeRestClient;
import com.example.leaveservice.Entity.BalanceHistory;
import com.example.leaveservice.Entity.Enums.LeaveType;
import com.example.leaveservice.Entity.LeaveBalance;
import com.example.leaveservice.Exceptions.LeaveBalanceExceptions.InvalidBalanceAdjustmentException;
import com.example.leaveservice.Mapper.LeaveBalanceMapper;
import com.example.leaveservice.Repository.LeaveBalanceRepository;
import com.example.leaveservice.config.Security.SecurityUtils;
import com.example.leaveservice.dto.request.BalanceAdjustmentRequest;
import com.example.leaveservice.dto.response.LeaveBalanceResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
@Slf4j
@Service
@RequiredArgsConstructor
public class LeaveBalanceServiceImp implements LeaveBalanceService {

    //  Utilisation du client avec CircuitBreaker + Retry
    private final EmployeeClientService employeeClientService;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private static final ZoneId ZONE = ZoneId.of("Africa/Casablanca");

    @Override
    public LeaveBalanceResponse getMyBalance() {
        Long employeeId = employeeClientService.getCurrentEmployee().id();
        return LeaveBalanceMapper.toDto(findCurrentYearBalance(employeeId));
    }

    @Override
    public LeaveBalanceResponse getBalanceByEmployeeId(Long employeeId) {
        if (!SecurityUtils.isHrAdmin()) {
            Long managerId = employeeClientService.getCurrentEmployee().id();

            boolean inTeam = employeeClientService.getTeam(managerId).stream()
                    .anyMatch(member -> member.id().equals(employeeId));

            if (!inTeam) {
                throw new AccessDeniedException("This employee is not in your team");
            }
        }
        return LeaveBalanceMapper.toDto(findCurrentYearBalance(employeeId));
    }

    // AJUSTEMENT RH
    @Override
    @Transactional
    public LeaveBalanceResponse adjustBalance(Long employeeId, BalanceAdjustmentRequest request) {
        LeaveBalance balance = findCurrentYearBalance(employeeId);

        double newEntitlement = balance.getAnnualEntitlement() + request.variation();

        // Le solde restant ne doit pas devenir négatif
        if (newEntitlement < balance.getDaysUsed()) {
            throw new InvalidBalanceAdjustmentException();
        }

        balance.setAnnualEntitlement(newEntitlement);

        // Historique de l'ajustement
        BalanceHistory history = BalanceHistory.builder()
                .date(LocalDate.now(ZONE))
                .variation(request.variation())
                .reason(request.reason())
                .leaveBalance(balance)
                .build();
        balance.getHistories().add(history);

        // @PreUpdate recalcule remainingBalance, cascade ALL sauvegarde l'historique
        return LeaveBalanceMapper.toDto(leaveBalanceRepository.save(balance));
    }

    @Override
    @Transactional
    public void initializeBalance(Long employeeId) {
        int currentYear = getCurrentYear();

        if (leaveBalanceRepository.existsByEmployeeIdAndYear(employeeId, currentYear)) {
            log.warn("Leave balance already initialized for employee {}", employeeId);
            return;
        }

        try {
            LeaveBalance balance = LeaveBalance.builder()
                    .employeeId(employeeId)
                    .year(currentYear)
                    .annualEntitlement(18.0)
                    .histories(new ArrayList<>())
                    .build();
            leaveBalanceRepository.save(balance);
        } catch (DataIntegrityViolationException ex) {
            throw new RuntimeException("Failed to initialize leave balance for employee " + employeeId + " in year " + currentYear, ex);
        }
    }

    // HELPERS
    private LeaveBalance findCurrentYearBalance(Long employeeId) {
        int currentYear = getCurrentYear();
        return leaveBalanceRepository
                .findByEmployeeIdAndYear(employeeId, currentYear)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No leave balance found for employee " + employeeId + " in " + currentYear));
    }

    // la date Dynamique
    private int getCurrentYear() {
        return LocalDate.now(ZONE).getYear();
    }
}
