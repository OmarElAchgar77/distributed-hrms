package com.example.leaveservice.Mapper;

import com.example.leaveservice.Entity.Absence;
import com.example.leaveservice.dto.response.AbsenceResponse;

public class AbsenceMapper {


    public static AbsenceResponse toDto(Absence absence) {

        return new AbsenceResponse(
                absence.getId(),
                absence.getEmployeeId(),
                absence.getStartDate(),
                absence.getEndDate(),
                absence.getAbsenceType(),
                absence.getJustification(),
                absence.getLeaveRequest() != null
                        ? absence.getLeaveRequest().getId()
                        : null
        );
    }
}