package com.example.leaveservice.Service.LeaveBalanceService;

import com.example.leaveservice.Client.CircuitBreakerFallBack.EmployeeClientService;
import com.example.leaveservice.Client.EmployeeRestClient;
import com.example.leaveservice.Entity.BalanceHistory;
import com.example.leaveservice.Entity.Enums.LeaveType;
import com.example.leaveservice.Entity.LeaveBalance;
import com.example.leaveservice.Entity.LeaveRequest;
import com.example.leaveservice.Exceptions.LeaveBalanceExceptions.InsufficientLeaveBalanceException;
import com.example.leaveservice.Exceptions.LeaveBalanceExceptions.InvalidBalanceAdjustmentException;
import com.example.leaveservice.Exceptions.LeaveRequestOverlapException.LeaveRequestOverlapException;
import com.example.leaveservice.Kafka.Event.LeaveBalanceUpdatedEvent;
import com.example.leaveservice.Kafka.Producer.LeaveEventProducer;
import com.example.leaveservice.Mapper.LeaveBalanceMapper;
import com.example.leaveservice.Repository.LeaveBalanceRepository;
import com.example.leaveservice.config.Security.SecurityUtils;
import com.example.leaveservice.dto.request.BalanceAdjustmentRequest;
import com.example.leaveservice.dto.request.LeaveRequestDto;
import com.example.leaveservice.dto.response.LeaveBalanceResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.DayOfWeek;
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
    private final TransactionTemplate transactionTemplate;
    private final LeaveEventProducer leaveEventProducer;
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
        LeaveBalanceUpdatedEvent event = transactionTemplate.execute(status -> {
            LeaveBalance balance = findCurrentYearBalance(employeeId);

            double previousBalance = balance.getRemainingBalance();
            double newEntitlement = balance.getAnnualEntitlement() + request.variation();

            if (newEntitlement < balance.getDaysUsed()) {
                throw new InvalidBalanceAdjustmentException();
            }

            balance.setAnnualEntitlement(newEntitlement);
            double newBalance = newEntitlement - balance.getDaysUsed();

            BalanceHistory history = BalanceHistory.builder()
                    .date(LocalDate.now(ZONE))
                    .variation(request.variation())
                    .reason(request.reason())
                    .leaveBalance(balance)
                    .build();
            balance.getHistories().add(history);

            leaveBalanceRepository.save(balance);

            return new LeaveBalanceUpdatedEvent(
                    employeeId,
                    LeaveType.ANNUAL,
                    previousBalance,
                    newBalance
            );
        });

        if (event != null) {
            leaveEventProducer.publishLeaveBalanceEvent(event);
        }

        return getBalanceByEmployeeId(employeeId);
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


    // appelée DANS la transaction de approveRequest
    @Override
    public LeaveBalanceUpdatedEvent deductLeaveBalance(LeaveRequest request) {
        // 1. Ne déduire du solde que pour les congés payés
        if (request.getLeaveType() != LeaveType.ANNUAL) {
            return null;
        }

        // 2. Calculer le nombre de jours ouvrés (hors samedi/dimanche)
        double requestedDays = calculateWorkingDays(request.getStartDate(), request.getEndDate());

        if (requestedDays <= 0) {
            throw new LeaveRequestOverlapException("Leave request must contain at least one working day");
        }

        // 3. Récupérer le solde de l'année du congé
        int leaveYear = request.getStartDate().getYear();
        LeaveBalance balance = leaveBalanceRepository
                .findByEmployeeIdAndYear(request.getEmployeeId(), leaveYear)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No leave balance found for employee " + request.getEmployeeId() + " in " + leaveYear));

        // 4. Vérifier que le solde restant est suffisant
        if (balance.getRemainingBalance() < requestedDays) {
            throw new InsufficientLeaveBalanceException(balance, requestedDays);
        }

        // 5. Capturer l'ancien solde AVANT modification et calculer le nouveau
        double previousBalance = balance.getRemainingBalance();
        double newBalance = previousBalance - requestedDays;

        balance.setDaysUsed(balance.getDaysUsed() + requestedDays);
        // Met à jour l'objet en mémoire immédiatement => pour avoir resultat correcte en kafka
        balance.setRemainingBalance(newBalance);

        // 6. Tracer la déduction dans l'historique du solde
        BalanceHistory history = BalanceHistory.builder()
                .date(LocalDate.now(ZONE))
                .variation(-requestedDays)
                .reason("Leave request approved (#" + request.getId() + ")")
                .leaveBalance(balance)
                .build();
        balance.getHistories().add(history);

        leaveBalanceRepository.save(balance);

        // 7. Retourner l'événement prêt à être publié après le commit
        return new LeaveBalanceUpdatedEvent(
                request.getEmployeeId(),
                LeaveType.ANNUAL,
                previousBalance,
                newBalance
        );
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

    //  Calcul des jours ouvrés (du lundi au vendredi)
    private double calculateWorkingDays(LocalDate startDate, LocalDate endDate) {
        long workingDays = startDate.datesUntil(endDate.plusDays(1))
                .filter(date -> date.getDayOfWeek() != DayOfWeek.SATURDAY
                        && date.getDayOfWeek() != DayOfWeek.SUNDAY)
                .count();
        return (double) workingDays;
    }

}
