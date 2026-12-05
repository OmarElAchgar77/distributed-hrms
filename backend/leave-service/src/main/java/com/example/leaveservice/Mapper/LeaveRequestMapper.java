package com.example.leaveservice.Mapper;

import com.example.leaveservice.Entity.LeaveRequest;
import com.example.leaveservice.dto.request.LeaveRequestDto;
import com.example.leaveservice.dto.response.LeaveResponseDto;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;

public class LeaveRequestMapper {

    // DTO -> Entity
    public static LeaveRequest toEntity(LeaveRequestDto dto) {

        LeaveRequest request = new LeaveRequest();

        request.setStartDate(dto.startDate());
        request.setEndDate(dto.endDate());
        request.setLeaveType(dto.leaveType());
        request.setReason(dto.reason());

        return request;
    }

    // Entity -> DTO
    public static LeaveResponseDto toDto(LeaveRequest request) {
        BigDecimal days = BigDecimal.valueOf(
                ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate()) + 1);

        return new LeaveResponseDto(
                request.getId(),
                request.getEmployeeId(),
                request.getLeaveType(),
                request.getStartDate(),
                request.getEndDate(),
                days,
                request.getReason(),
                request.getStatus(),
                request.getDecisionComment(),
                request.getRequestDate() != null ? request.getRequestDate().atStartOfDay() : null,
                request.getDecisionDate() != null ? request.getDecisionDate().atStartOfDay() : null
        );
    }
}