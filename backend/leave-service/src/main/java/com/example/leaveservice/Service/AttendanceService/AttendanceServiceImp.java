package com.example.leaveservice.Service.AttendanceService;

import com.example.leaveservice.Client.CircuitBreakerFallBack.EmployeeClientService;
import com.example.leaveservice.Entity.Attendance;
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class AttendanceServiceImp implements AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeClientService employeeClientService;
    private final TransactionTemplate transactionTemplate;
    private static final ZoneId ZONE = ZoneId.of("Africa/Casablanca");
    // CHECK-IN
    @Override
    public AttendanceResponse checkIn() {
        // 1. Appel HTTP  (sans transaction DB)
        Long employeeId = employeeClientService.getCurrentEmployee().id();

        // 2 transaction s'ouvre ici et se ferme automatiquement à la fin de l'exécution du code dans le bloc execute()
        return transactionTemplate.execute(status -> {
            LocalDate today = LocalDate.now(ZONE);
            LocalTime now = LocalTime.now(ZONE);

            if (attendanceRepository.findByEmployeeIdAndDate(employeeId, today).isPresent()) {
                throw new AlreadyCheckedInException();
            }

            Attendance attendance = Attendance.builder()
                    .employeeId(employeeId)
                    .date(today)
                    .checkInTime(now)
                    .build();

            Attendance savedAttendance = attendanceRepository.save(attendance);
            return AttendanceMapper.toDto(savedAttendance);
        });
    }

    // CHECK-OUT
    @Override
    public AttendanceResponse checkOut() {

        Long employeeId = employeeClientService.getCurrentEmployee().id();

        // 2 Transaction DB
        return transactionTemplate.execute(status -> {
            LocalDate today = LocalDate.now(ZONE);
            LocalTime now = LocalTime.now(ZONE);

            Attendance attendance = attendanceRepository
                    .findByEmployeeIdAndDate(employeeId, today)
                    .orElseThrow(NotCheckedInException::new);

            if (attendance.getCheckOutTime() != null) {
                throw new AlreadyCheckedOutException();
            }

            if (now.isBefore(attendance.getCheckInTime())) {
                throw new InvalidCheckOutTimeException();
            }

            attendance.setCheckOutTime(now);
            Attendance updatedAttendance = attendanceRepository.save(attendance);
            return AttendanceMapper.toDto(updatedAttendance);
        });
    }

    // My ATTENDANCES
    @Override
    public Page<AttendanceResponse> getMyAttendances(Pageable pageable) {
        Long employeeId = employeeClientService.getCurrentEmployee().id();

        return attendanceRepository
                .findByEmployeeId(employeeId, pageable)
                .map(AttendanceMapper::toDto);
    }

    // Attendance records of a specific employee
    @Override
    public Page<AttendanceResponse> getAttendancesByEmployeeId(Long employeeId, Pageable pageable) {
        // Les appels HTTP passes les premiers
        if (!SecurityUtils.isHrAdmin()) {
            Long managerId = employeeClientService.getCurrentEmployee().id();

            boolean inTeam = employeeClientService.getTeam(managerId).stream()
                    .anyMatch(member -> member.id().equals(employeeId));

            if (!inTeam) {
                throw new AccessDeniedException("This employee is not in your team");
            }
        }

        // Select
        return attendanceRepository
                .findByEmployeeId(employeeId, pageable)
                .map(AttendanceMapper::toDto);
    }

    // ALL ATTENDANCE RECORDS WITH FILTERS
    @Override
    @Transactional(readOnly = true) // sans appel http donc transaction 100%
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