package com.example.leaveservice.Service.AttendanceService;

import com.example.leaveservice.Client.EmployeeRestClient;
import com.example.leaveservice.Entity.Attendance;
import com.example.leaveservice.Exceptions.AttendanceException;
import com.example.leaveservice.Exceptions.AttendanceExceptions.AlreadyCheckedInException;
import com.example.leaveservice.Exceptions.AttendanceExceptions.AlreadyCheckedOutException;
import com.example.leaveservice.Exceptions.AttendanceExceptions.InvalidCheckOutTimeException;
import com.example.leaveservice.Exceptions.AttendanceExceptions.NotCheckedInException;
import com.example.leaveservice.Mapper.AttendanceMapper;
import com.example.leaveservice.Repository.AttendanceRepository;
import com.example.leaveservice.Repository.AttendanceSpecification;
import com.example.leaveservice.config.Security.SecurityUtils;
import com.example.leaveservice.dto.response.AttendanceResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
@Transactional
public class AttendanceServiceImp implements AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRestClient employeeRestClient;
    private static final ZoneId ZONE = ZoneId.of("Africa/Casablanca");
    // CHECK-IN
    @Override
    public AttendanceResponse checkIn() {

        Long employeeId =
                employeeRestClient.getCurrentEmployee().id();

        LocalDate today = LocalDate.now(
                ZONE
        );

        LocalTime now = LocalTime.now(
                ZONE
        );

        // Verified if a attendance record already exists for today
        if (attendanceRepository
                .findByEmployeeIdAndDate(employeeId, today)
                .isPresent()) {
            throw new AlreadyCheckedInException();
        }

        // Create a new attendance record for today
        Attendance attendance = Attendance.builder()
                .employeeId(employeeId)
                .date(today)
                .checkInTime(now)
                .build();

        Attendance savedAttendance =
                attendanceRepository.save(attendance);

        return AttendanceMapper.toDto(savedAttendance);
    }

    // CHECK-OUT
    @Override
    public AttendanceResponse checkOut() {

        Long employeeId =
                employeeRestClient.getCurrentEmployee().id();

        LocalDate today = LocalDate.now(
                ZONE
        );

        LocalTime now = LocalTime.now(
                ZONE
        );

        // Retrieve the attendance record for today
        Attendance attendance = attendanceRepository
                .findByEmployeeIdAndDate(employeeId, today)
                .orElseThrow(() -> new NotCheckedInException());

        // Verify if the checkout time is already recorded
        if (attendance.getCheckOutTime() != null) {
            throw new AlreadyCheckedOutException();
        }

        // Verify if the checkout time is after the check-in time
        if (now.isBefore(attendance.getCheckInTime())) {
            throw new InvalidCheckOutTimeException();
        }

        // Record the checkout time
        attendance.setCheckOutTime(now);

        // Save the updated attendance record @PreUpdate
        Attendance updatedAttendance =
                attendanceRepository.save(attendance);

        return AttendanceMapper.toDto(updatedAttendance);
    }

    // My ATTENDANCES
    @Override
    @Transactional(readOnly = true)
    public Page<AttendanceResponse> getMyAttendances(
            Pageable pageable) {

        Long employeeId =
                employeeRestClient.getCurrentEmployee().id();

        return attendanceRepository
                .findByEmployeeId(employeeId, pageable)
                .map(AttendanceMapper::toDto);
    }

    // Attendance records of a specific employee
    @Override
    @Transactional(readOnly = true)
    public Page<AttendanceResponse> getAttendancesByEmployeeId(Long employeeId, Pageable pageable) {

        if (!SecurityUtils.isHrAdmin()) {
            Long managerId = employeeRestClient.getCurrentEmployee().id();

            boolean inTeam = employeeRestClient.getTeam(managerId).stream()
                    .anyMatch(member -> member.id().equals(employeeId));

            if (!inTeam) {
                throw new AccessDeniedException("This employee is not in your team");
            }
        }

        return attendanceRepository
                .findByEmployeeId(employeeId, pageable)
                .map(AttendanceMapper::toDto);
    }

    // ALL ATTENDANCE RECORDS WITH FILTERS
    @Override
    @Transactional(readOnly = true)
    public Page<AttendanceResponse> getAllAttendances(
            LocalDate date,
            Long employeeId,
            Pageable pageable) {

        Specification<Attendance> specification =
                AttendanceSpecification.filter(date, employeeId);

        return attendanceRepository
                .findAll(specification, pageable)
                .map(AttendanceMapper::toDto);
    }
}