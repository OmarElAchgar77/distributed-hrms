package com.example.leaveservice.Service.AttendanceService;

import com.example.leaveservice.dto.response.AttendanceResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceService {

    // Record an employee's check-in
    AttendanceResponse checkIn();

    // Record an employee's check-out
    AttendanceResponse checkOut();

    // Get my own attendance records
    Page<AttendanceResponse> getMyAttendances(Pageable pageable);

    // Get the attendance records of an employee
    Page<AttendanceResponse> getAttendancesByEmployeeId(Long employeeId, Pageable pageable) ;

    // Get all attendance records with filters
    Page<AttendanceResponse> getAllAttendances(LocalDate date, Long employeeId, Pageable pageable);
}