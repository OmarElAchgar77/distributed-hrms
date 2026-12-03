package com.example.leaveservice.Service.AbsenceService;

import com.example.leaveservice.Client.CircuitBreakerFallBack.EmployeeClientService;
import com.example.leaveservice.Client.EmployeeRestClient;
import com.example.leaveservice.Entity.Absence;
import com.example.leaveservice.Entity.Enums.AbsenceType;
import com.example.leaveservice.Entity.Enums.LeaveStatus;
import com.example.leaveservice.Exceptions.AbsenceExceptions.AbsenceNotFoundException;
import com.example.leaveservice.Kafka.Event.AbsenceRecordedEvent;
import com.example.leaveservice.Kafka.Producer.LeaveEventProducer;
import com.example.leaveservice.Mapper.AbsenceMapper;
import com.example.leaveservice.Repository.AbsenceRepository;
import com.example.leaveservice.Repository.AttendanceRepository;
import com.example.leaveservice.Repository.LeaveRequestRepository;
import com.example.leaveservice.config.Security.SecurityUtils;
import com.example.leaveservice.dto.EmployeeDTO.EmployeeResponseDto;
import com.example.leaveservice.dto.request.AbsenceJustificationRequest;
import com.example.leaveservice.dto.response.AbsenceResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AbsenceServiceImp implements AbsenceService {

    private final AbsenceRepository absenceRepository;
    //  CircuitBreaker + Retry
    private final EmployeeClientService employeeClientService;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final TransactionTemplate transactionTemplate;
    private final LeaveEventProducer leaveEventProducer;

    // GET ALL ABSENCES
    @Override
    public Page<AbsenceResponse> getAllAbsences(Pageable pageable) {
        return absenceRepository.findAll(pageable)
                .map(AbsenceMapper::toDto);
    }

    // GET ABSENCE BY ID
    @Override
    public AbsenceResponse getAbsenceById(Long id) {
        Absence absence = absenceRepository.findById(id)
                .orElseThrow(() -> new AbsenceNotFoundException(id));

        // 1. HR_ADMIN a accès à toutes les absences sans appel HTTP supplémentaire
        if (SecurityUtils.isHrAdmin()) {
            return AbsenceMapper.toDto(absence);
        }

        // 2. Récupérer l'ID de l'utilisateur connecté (EMPLOYEE ou MANAGER)
        Long currentUserId = employeeClientService.getCurrentEmployee().id();
        Long targetEmployeeId = absence.getEmployeeId();

        // 3. Si c'est sa propre absence -> Autorisé (valable pour EMPLOYEE et MANAGER)
        if (targetEmployeeId.equals(currentUserId)) {
            return AbsenceMapper.toDto(absence);
        }

        // 4. Si c'est un MANAGER -> Vérifier que l'employé fait partie de son équipe
        if (SecurityUtils.isManager()) {
            boolean inTeam = employeeClientService.getTeam(currentUserId).stream()
                    .anyMatch(member -> member.id().equals(targetEmployeeId));

            if (inTeam) {
                return AbsenceMapper.toDto(absence);
            }
        }

        // 5. Dans tous les autres cas -> Accès refusé (403 Forbidden)
        throw new AccessDeniedException("You are not authorized to view this absence");
    }

    // JUSTIFY ABSENCE
    @Override
    public AbsenceResponse justifyAbsence(Long id, AbsenceJustificationRequest request) {

        Long currentEmployeeId = SecurityUtils.isHrAdmin()
                ? null
                : employeeClientService.getCurrentEmployee().id();

        return transactionTemplate.execute(status -> {
            Absence absence = absenceRepository.findById(id)
                    .orElseThrow(() -> new AbsenceNotFoundException(id));

            if (currentEmployeeId != null && !absence.getEmployeeId().equals(currentEmployeeId)) {
                throw new AccessDeniedException("You can only justify your own absences");
            }

            absence.setJustification(request.justification());
            absence.setAbsenceType(AbsenceType.JUSTIFIED);

            return AbsenceMapper.toDto(absenceRepository.save(absence));
        });
    }

    // GET MY ABSENCES
    @Override
    public Page<AbsenceResponse> getMyAbsences(Pageable pageable) {
        Long employeeId = employeeClientService.getCurrentEmployee().id();
        return absenceRepository.findByEmployeeId(employeeId, pageable)
                .map(AbsenceMapper::toDto);
    }

    // DÉTECTION AUTOMATIQUE DES ABSENCES
    @Override
    public void detectAbsences(LocalDate date) {
        // Ne pas exécuter le week-end
        if (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return;
        }

        List<EmployeeResponseDto> activeEmployees = employeeClientService.getActiveEmployees();
        if (activeEmployees.isEmpty()) {
            return;
        }

        // Transaction DB courte : retourne la liste sauvegardée (avec les IDs générés)
        List<Absence> savedAbsences = transactionTemplate.execute(status -> {
            Set<Long> presentEmployeeIds = attendanceRepository.findEmployeeIdsPresentOnDate(date);
            Set<Long> onLeaveEmployeeIds = leaveRequestRepository.findEmployeeIdsOnApprovedLeave(date, LeaveStatus.APPROVED);
            Set<Long> alreadyAbsentIds = absenceRepository.findEmployeeIdsAbsentOnDate(date);

            List<Absence> absencesToCreate = activeEmployees.stream()
                    .map(EmployeeResponseDto::id)
                    .filter(id -> !presentEmployeeIds.contains(id))
                    .filter(id -> !onLeaveEmployeeIds.contains(id))
                    .filter(id -> !alreadyAbsentIds.contains(id))
                    .map(id -> Absence.builder()
                            .employeeId(id)
                            .startDate(date)
                            .endDate(date)
                            .absenceType(AbsenceType.UNJUSTIFIED)
                            .justification(null)
                            .build())
                    .toList();

            return absencesToCreate.isEmpty()
                    ? List.of()
                    : absenceRepository.saveAll(absencesToCreate);
        });

        // 4. Publication Kafka APRÈS le commit en base de données
        if (savedAbsences != null && !savedAbsences.isEmpty()) {
            savedAbsences.forEach(absence ->
                    leaveEventProducer.publishAttendanceOrAbsenceEvent(
                            absence.getEmployeeId(),
                            new AbsenceRecordedEvent(
                                    absence.getId(),
                                    absence.getEmployeeId(),
                                    absence.getStartDate(),
                                    absence.getAbsenceType()
                            )
                    )
            );
        }
    }}
