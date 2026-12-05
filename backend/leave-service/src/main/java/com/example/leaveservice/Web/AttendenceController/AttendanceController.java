package com.example.leaveservice.Web.AttendenceController;

import com.example.leaveservice.dto.response.AttendanceResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;

public interface AttendanceController {

    //POST /attendance/check-in
    ResponseEntity<AttendanceResponse> checkIn();

    //POST /attendance/check-out
    ResponseEntity<AttendanceResponse> checkOut();

    //GET /attendance/me
    ResponseEntity<Page<AttendanceResponse>> getMyAttendances(Pageable pageable);

    //GET /attendance/{employeeId}
    ResponseEntity<Page<AttendanceResponse>> getAttendancesByEmployeeId(Long employeeId, Pageable pageable);

    //GET /attendance
    ResponseEntity<Page<AttendanceResponse>> getAllAttendances(LocalDate date, Long employeeId, Pageable pageable);

}
