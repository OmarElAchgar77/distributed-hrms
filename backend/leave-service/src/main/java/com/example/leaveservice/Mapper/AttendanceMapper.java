package com.example.leaveservice.Mapper;

import com.example.leaveservice.Entity.Attendance;
import com.example.leaveservice.dto.response.AttendanceResponse;

 public class AttendanceMapper {

    // Entity -> DTO
    public static AttendanceResponse toDto(Attendance attendance) {

        return new AttendanceResponse(
                attendance.getId(),
                attendance.getEmployeeId(),
                attendance.getDate(),
                attendance.getCheckInTime(),
                attendance.getCheckOutTime(),
                attendance.getWorkDuration()
        );
    }
}