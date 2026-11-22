package com.example.leaveservice.Service.LeaveBalanceService;

import com.example.leaveservice.Client.EmployeeRestClient;
import com.example.leaveservice.Entity.BalanceHistory;
import com.example.leaveservice.Entity.Enums.LeaveType;
import com.example.leaveservice.Entity.LeaveBalance;
import com.example.leaveservice.Exceptions.LeaveBalanceExceptions.InvalidBalanceAdjustmentException;
import com.example.leaveservice.Mapper.LeaveBalanceMapper;
import com.example.leaveservice.Repository.LeaveBalanceRepository;
import com.example.leaveservice.dto.request.BalanceAdjustmentRequest;
import com.example.leaveservice.dto.response.LeaveBalanceResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;

@Service
@Transactional
@RequiredArgsConstructor
public class LeaveBalanceServiceImp implements LeaveBalanceService {
    private final EmployeeRestClient employeeRestClient;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private static final ZoneId ZONE = ZoneId.of("Africa/Casablanca");
    private final int year = LocalDate.now(ZONE).getYear();

    @Override
    public LeaveBalanceResponse getMyBalance() {
        Long employeeId =
                employeeRestClient.getCurrentEmployee().id();

        return LeaveBalanceMapper.toDto(findCurrentYearBalance(employeeId));
    }

    @Override
    public LeaveBalanceResponse getBalanceByEmployeeId(Long employeeId) {
        return LeaveBalanceMapper.toDto(findCurrentYearBalance(employeeId));
    }

    // AJUSTEMENT RH
    @Override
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

        if (leaveBalanceRepository.existsByEmployeeIdAndYear(employeeId, year)) {
            return;
        }

        LeaveBalance balance = LeaveBalance.builder()
                .employeeId(employeeId)
                .year(year)
                .annualEntitlement(18.0)
                .histories(new ArrayList<>())
                .build();
        leaveBalanceRepository.save(balance);
    }

    // HELPER
    private LeaveBalance findCurrentYearBalance(Long employeeId) {
        return leaveBalanceRepository
                .findByEmployeeIdAndYear(employeeId, year)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No leave balance found for employee " + employeeId + " in " + year));
    }
}
