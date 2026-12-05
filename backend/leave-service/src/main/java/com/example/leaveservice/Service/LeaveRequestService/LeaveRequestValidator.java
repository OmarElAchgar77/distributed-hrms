package com.example.leaveservice.Service.LeaveRequestService;

import com.example.leaveservice.Client.CircuitBreakerFallBack.EmployeeClientService;
import com.example.leaveservice.Entity.Absence;
import com.example.leaveservice.Entity.Enums.AbsenceType;
import com.example.leaveservice.Entity.LeaveRequest;
import com.example.leaveservice.Repository.AbsenceRepository;
import com.example.leaveservice.config.Security.SecurityUtils;
import com.example.leaveservice.dto.request.LeaveRequestDto;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

@Component
@RequiredArgsConstructor
public class LeaveRequestValidator {

    private final EmployeeClientService employeeClientService;
    private final AbsenceRepository absenceRepository;
    private static final ZoneId ZONE_ID = ZoneId.of("Africa/Casablanca");

    public void validateDates(LeaveRequestDto request) {
        if (request.startDate() == null || request.endDate() == null) {
            throw new IllegalArgumentException("Start date and end date are required");
        }
        if (request.startDate().isAfter(request.endDate())) {
            throw new IllegalArgumentException("Start date cannot be after end date");
        }
        if (request.startDate().isBefore(LocalDate.now(ZONE_ID))) {
            throw new IllegalArgumentException("Start date cannot be in the past");
        }
    }

    public Long validateCanManageAndGetValidatorId(LeaveRequest request) {
        Long validatorId = employeeClientService.getCurrentEmployee().id();

        if (request.getEmployeeId().equals(validatorId)) {
            throw new AccessDeniedException("You cannot approve or reject your own leave request");
        }

        if (SecurityUtils.isHrAdmin()) {
            return validatorId;
        }

        if (SecurityUtils.isManager()) {
            boolean isTeamMember = employeeClientService.getTeam(validatorId).stream()
                    .anyMatch(emp -> emp.id().equals(request.getEmployeeId()));

            if (!isTeamMember) {
                throw new AccessDeniedException("You can only manage leave requests from your team");
            }
            return validatorId;
        }

        throw new AccessDeniedException("You are not authorized to manage leave requests");
    }


    Absence createAbsenceFromApprovedLeave(LeaveRequest leaveRequest) {
        Absence absence = Absence.builder()
                .employeeId(leaveRequest.getEmployeeId())
                .startDate(leaveRequest.getStartDate())
                .endDate(leaveRequest.getEndDate())
                .absenceType(AbsenceType.JUSTIFIED)
                .justification("Leave approved (" + leaveRequest.getLeaveType() + ")")
                .leaveRequest(leaveRequest) // Remplissage de leave_request_id
                .build();

       return absenceRepository.save(absence);
    }
}

