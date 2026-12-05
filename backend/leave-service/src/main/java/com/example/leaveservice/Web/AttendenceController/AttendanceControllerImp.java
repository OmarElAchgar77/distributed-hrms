package com.example.leaveservice.Web.AttendenceController;


import com.example.leaveservice.Service.AttendanceService.AttendanceService;
import com.example.leaveservice.dto.response.AttendanceResponse;
import jakarta.annotation.security.PermitAll;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;


@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AttendanceControllerImp {

    private final AttendanceService attendanceService;

    // Check-in
    @PreAuthorize("hasAnyAuthority('EMPLOYEE', 'MANAGER', 'HR_ADMIN')")
    @PostMapping("/attendance/check-in")
    public AttendanceResponse checkIn() {

        return   attendanceService.checkIn();
    }

    // Check-out
    @PreAuthorize("hasAnyAuthority('EMPLOYEE', 'MANAGER', 'HR_ADMIN')")
    @PostMapping("/attendance/check-out")
    public ResponseEntity<AttendanceResponse> checkOut() {

        return ResponseEntity.ok(attendanceService.checkOut());
    }

    // Get my attendance
    @PreAuthorize("hasAnyAuthority('EMPLOYEE', 'MANAGER', 'HR_ADMIN')")
    @GetMapping("/attendance/me")
    public ResponseEntity<Page<AttendanceResponse>> getMyAttendances(
            Pageable pageable) {

        return ResponseEntity.ok(
                attendanceService.getMyAttendances(pageable));
    }

    // Get employee attendance
    @PreAuthorize("hasAnyAuthority('MANAGER', 'HR_ADMIN')")
    @GetMapping("/attendance/{employeeId}")
    public ResponseEntity<Page<AttendanceResponse>> getAttendancesByEmployeeId(
            @PathVariable Long employeeId,
            Pageable pageable) {

        return ResponseEntity.ok(
                attendanceService.getAttendancesByEmployeeId(
                        employeeId, pageable));
    }

    // Get all attendance with filters
    @PreAuthorize("hasAuthority('HR_ADMIN')")
    @GetMapping("/attendance")
    public ResponseEntity<Page<AttendanceResponse>> getAllAttendances(
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) Long employeeId,
            Pageable pageable) {

        return ResponseEntity.ok(
                attendanceService.getAllAttendances(
                        date, employeeId, pageable));
    }

}
