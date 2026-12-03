package com.example.leaveservice.Service.LeaveRequestService;

import com.example.leaveservice.Client.CircuitBreakerFallBack.EmployeeClientService;
import com.example.leaveservice.Client.EmployeeRestClient;
import com.example.leaveservice.Entity.Absence;
import com.example.leaveservice.Entity.Enums.LeaveStatus;
import com.example.leaveservice.Entity.LeaveRequest;
import com.example.leaveservice.Exceptions.LeaveRequestOverlapException.LeaveRequestOverlapException;
import com.example.leaveservice.Kafka.Event.*;
import com.example.leaveservice.Kafka.Producer.LeaveEventProducer;
import com.example.leaveservice.Mapper.LeaveRequestMapper;
import com.example.leaveservice.Repository.LeaveRequestRepository;
import com.example.leaveservice.Service.LeaveBalanceService.LeaveBalanceService;
import com.example.leaveservice.config.Security.SecurityUtils;
import com.example.leaveservice.dto.EmployeeDTO.EmployeeResponseDto;
import com.example.leaveservice.dto.request.LeaveRequestDto;
import com.example.leaveservice.dto.response.LeaveResponseDto;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LeaveRequestServiceImp implements LeaveRequestService {
    private final LeaveBalanceService leaveBalanceService;
    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeClientService employeeClientService;
    private final TransactionTemplate transactionTemplate;
    private final LeaveRequestValidator leaveRequestValidator;
    private final LeaveEventProducer leaveEventProducer;
    private static final ZoneId ZONE_ID = ZoneId.of("Africa/Casablanca");

    // CREATE REQUEST
    @Override
    public LeaveResponseDto createRequest(LeaveRequestDto request) {
        // 1. Validation Fail-Fast AVANT tout appel réseau ou DB
        leaveRequestValidator.validateDates(request);

        // 2. Appel HTTP isolé (sans transaction DB ouverte)
        Long employeeId = getCurrentEmployeeId();

        // 3. Transaction DB courte pour la vérification et la sauvegarde
        LeaveResponseDto response = transactionTemplate.execute(status -> {
            List<LeaveStatus> blockingStatuses = List.of(
                    LeaveStatus.PENDING,
                    LeaveStatus.APPROVED
            );

            boolean overlapping = leaveRequestRepository
                    .existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                            employeeId,
                            blockingStatuses,
                            request.endDate(),
                            request.startDate()
                    );

            if (overlapping) {
                throw new LeaveRequestOverlapException(
                        "You already have a leave request for this period"
                );
            }

            LeaveRequest leaveRequest = LeaveRequest.builder()
                    .employeeId(employeeId)
                    .requestDate(LocalDate.now(ZONE_ID))
                    .startDate(request.startDate())
                    .endDate(request.endDate())
                    .leaveType(request.leaveType())
                    .reason(request.reason())
                    .status(LeaveStatus.PENDING)
                    .build();

            return LeaveRequestMapper.toDto(leaveRequestRepository.save(leaveRequest));
        });

        // 4. Publication Kafka APRÈS le commit en base de données
        if (response != null) {
            leaveEventProducer.publishLeaveEvent(
                    employeeId,
                    new LeaveRequestedEvent(
                            response.id(),
                            employeeId,
                            response.type(),
                            response.startDate(),
                            response.endDate()
                    )
            );
        }

        return response;
    }


    // GET ALL REQUESTS ACCORDING TO ROLE
    @Override
    public Page<LeaveResponseDto> getAllRequests(Pageable pageable) {
        // HR_ADMIN : toutes les demandes (0 appel HTTP)
        if (SecurityUtils.isHrAdmin()) {
            return leaveRequestRepository
                    .findAllByOrderByRequestDateDesc(pageable)
                    .map(LeaveRequestMapper::toDto);
        }

        // Appel HTTP isolé pour récupérer l'utilisateur courant
        Long currentEmployeeId = getCurrentEmployeeId();

        // MANAGER : demandes de son équipe et ses propres demandes
        if (SecurityUtils.isManager()) {
            List<Long> teamIds = employeeClientService.getTeam(currentEmployeeId).stream()
                    .map(EmployeeResponseDto::id)
                    .collect(Collectors.toCollection(ArrayList::new));

            // Décommentez la ligne suivante si le manager doit aussi voir ses propres demandes ici :
             teamIds.add(currentEmployeeId);

            if (teamIds.isEmpty()) {
                return Page.empty(pageable);
            }

            return leaveRequestRepository
                    .findByEmployeeIdInOrderByRequestDateDesc(teamIds, pageable)
                    .map(LeaveRequestMapper::toDto);

        }

        // EMPLOYEE : uniquement ses propres demandes
        if (SecurityUtils.isEmployee()) {
            return leaveRequestRepository
                    .findByEmployeeIdOrderByRequestDateDesc(currentEmployeeId, pageable)
                    .map(LeaveRequestMapper::toDto);
        }

        throw new AccessDeniedException(
                "You are not authorized to access leave requests"
        );
    }

    // GET REQUEST BY ID
    @Override
    public LeaveResponseDto getRequestById(Long id) {
        LeaveRequest request = findRequestById(id);

        // 1. HR_ADMIN peut tout voir (0 appel HTTP)
        if (SecurityUtils.isHrAdmin()) {
            return LeaveRequestMapper.toDto(request);
        }

        // 2. Récupérer l'ID de l'utilisateur courant (appel HTTP isolé)
        Long currentEmployeeId = employeeClientService.getCurrentEmployee().id();

        // 3. Tout utilisateur (EMPLOYEE ou MANAGER) peut voir sa propre demande
        if (request.getEmployeeId().equals(currentEmployeeId)) {
            return LeaveRequestMapper.toDto(request);
        }

        // 4. MANAGER peut voir les demandes des membres de son équipe
        if (SecurityUtils.isManager()) {
            boolean isTeamMember = employeeClientService.getTeam(currentEmployeeId).stream()
                    .anyMatch(employee -> employee.id().equals(request.getEmployeeId()));

            if (isTeamMember) {
                return LeaveRequestMapper.toDto(request);
            }
        }

        throw new AccessDeniedException("You are not authorized to access this leave request");
    }


    // GET MY REQUESTS
    @Override
    public Page<LeaveResponseDto> getMyRequests(Pageable pageable) {

        // Get current employee
        Long employeeId = getCurrentEmployeeId();

        // Get only his requests
        return leaveRequestRepository
                .findByEmployeeIdOrderByRequestDateDesc(employeeId, pageable)
                .map(LeaveRequestMapper::toDto);
    }


    @Override
    public LeaveResponseDto approveRequest(Long id) {
        LeaveRequest request = findRequestById(id);
        Long validatorId = leaveRequestValidator.validateCanManageAndGetValidatorId(request);

        // Transaction DB courte
        ApprovalContext context = transactionTemplate.execute(status -> {
            LeaveRequest managedRequest = findRequestById(id);

            if (managedRequest.getStatus() != LeaveStatus.PENDING) {
                throw new LeaveRequestOverlapException("Only pending requests can be approved");
            }

            // 1. Déduire le solde et récupérer l'event prêt
            LeaveBalanceUpdatedEvent balanceEvent = leaveBalanceService.deductLeaveBalance(managedRequest);

            managedRequest.setStatus(LeaveStatus.APPROVED);
            managedRequest.setDecisionDate(LocalDate.now(ZONE_ID));
            managedRequest.setValidatedByEmployeeId(validatorId);
            managedRequest.setDecisionComment(null);

            LeaveRequest updatedRequest = leaveRequestRepository.save(managedRequest);

            // 2. Créer l'absence et récupérer l'entité sauvegardée
            Absence savedAbsence = leaveRequestValidator.createAbsenceFromApprovedLeave(updatedRequest);

            return new ApprovalContext(
                    LeaveRequestMapper.toDto(updatedRequest),
                    balanceEvent,
                    savedAbsence
            );
        });

        // Publication Kafka APRÈS le commit en base de données
        if (context != null) {
            LeaveResponseDto response = context.response();

            // Topic 1 : hrms.leave.events -> LeaveApprovedEvent
            leaveEventProducer.publishLeaveEvent(
                    response.employeeId(),
                    new LeaveApprovedEvent(
                            response.id(),
                            response.employeeId(),
                            validatorId,
                            response.startDate(),
                            response.endDate()
                    )
            );

            // Topic 2 : hrms.leave-balance.events -> LeaveBalanceUpdatedEvent
            if (context.balanceEvent() != null) {
                leaveEventProducer.publishLeaveBalanceEvent(context.balanceEvent());
            }

            // Topic 3 : hrms.attendance.events -> AbsenceRecordedEvent
            Absence absence = context.absence();
            leaveEventProducer.publishAttendanceOrAbsenceEvent(
                    absence.getEmployeeId(),
                    new AbsenceRecordedEvent(
                            absence.getId(),
                            absence.getEmployeeId(),
                            absence.getStartDate(),
                            absence.getAbsenceType()
                    )
            );
        }

        return context != null ? context.response() : null;
    }

    // REJECT REQUEST
    @Override
    public LeaveResponseDto rejectRequest(Long id, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Rejection reason is required");
        }

        LeaveRequest request = findRequestById(id);
        Long validatorId = leaveRequestValidator.validateCanManageAndGetValidatorId(request);

        LeaveResponseDto response = transactionTemplate.execute(status -> {
            LeaveRequest managedRequest = findRequestById(id);

            if (managedRequest.getStatus() != LeaveStatus.PENDING) {
                throw new LeaveRequestOverlapException("Only pending requests can be rejected");
            }

            managedRequest.setStatus(LeaveStatus.REJECTED);
            managedRequest.setDecisionDate(LocalDate.now(ZONE_ID));
            managedRequest.setDecisionComment(reason);
            managedRequest.setValidatedByEmployeeId(validatorId);

            return LeaveRequestMapper.toDto(leaveRequestRepository.save(managedRequest));
        });

        if (response != null) {
            leaveEventProducer.publishLeaveEvent(
                    response.employeeId(),
                    new LeaveRejectedEvent(
                            response.id(),
                            response.employeeId(),
                            validatorId,
                            reason
                    )
            );
        }

        return response;
    }


    // CANCEL REQUEST
    @Override
    public LeaveResponseDto cancelRequest(Long id) {

        // 1. Get current employee
        Long employeeId = getCurrentEmployeeId();

        LeaveResponseDto response = transactionTemplate.execute(status -> {
                    LeaveRequest request = findRequestById(id);

                    // 3. Verify ownership
                    if (!request.getEmployeeId().equals(employeeId)) {
                        throw new AccessDeniedException(
                                "You cannot cancel another employee's request"
                        );
                    }

                    // 4. Check status
                    if (request.getStatus() != LeaveStatus.PENDING) {
                        throw new LeaveRequestOverlapException(
                                "Only pending requests can be cancelled"
                        );
                    }

                    // 5. Update status
                    request.setStatus(LeaveStatus.CANCELLED);

            return LeaveRequestMapper.toDto(leaveRequestRepository.save(request));
        });

        if (response != null) {
            leaveEventProducer.publishLeaveEvent(
                    employeeId,
                    new LeaveCancelledEvent(
                            response.id(),
                            employeeId,
                            "Cancelled by employee"
                    )
            );
        }

        return response;
    }


    /// PRIVATE HELPER METHODS
    private LeaveRequest findRequestById(Long id) {

        return leaveRequestRepository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Leave request not found with id: " + id
                        )
                );
    }

    private Long getCurrentEmployeeId() {

        return employeeClientService
                .getCurrentEmployee()
                .id();
    }
    // APPROVE REQUEST
    private record ApprovalContext(
            LeaveResponseDto response,
            LeaveBalanceUpdatedEvent balanceEvent,
            Absence absence
    ) {}

}


