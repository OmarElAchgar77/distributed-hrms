package com.example.leaveservice.Test;

import com.example.leaveservice.Client.EmployeeRestClient;
import com.example.leaveservice.Entity.Attendance;
import com.example.leaveservice.Exceptions.AttendanceException;
import com.example.leaveservice.Repository.AttendanceRepository;
import com.example.leaveservice.Service.AttendanceService.AttendanceServiceImp;
import com.example.leaveservice.dto.EmployeeDTO.EmployeeResponseDto;
import com.example.leaveservice.dto.response.AttendanceResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceImpTest {

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private EmployeeRestClient employeeRestClient;

    @InjectMocks
    private AttendanceServiceImp attendanceService;

    private static final Long EMPLOYEE_ID = 1L;

    private static final ZoneId ZONE =
            ZoneId.of("Africa/Casablanca");

    // Helper : retourne un vrai EmployeeResponseDto
    private EmployeeResponseDto mockCurrentEmployee() {

        EmployeeResponseDto employee =
                new EmployeeResponseDto(
                        EMPLOYEE_ID,
                        "Ahmed",
                        "Ali",
                        "ahmed@gmail.com"
                );
    //Principe de Subbling
        when(employeeRestClient.getCurrentEmployee())
                .thenReturn(employee);

        return employee;
    }

    // 1. CHECK IN

    @Test
    void shouldCheckInSuccessfully() {

        // Arrange
        mockCurrentEmployee();

        when(attendanceRepository.findByEmployeeIdAndDate(
                eq(EMPLOYEE_ID), any(LocalDate.class)))
                .thenReturn(Optional.empty());

        when(attendanceRepository.save(any(Attendance.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        AttendanceResponse result = attendanceService.checkIn();

        // Assert
        assertNotNull(result);

        ArgumentCaptor<Attendance> captor =
                ArgumentCaptor.forClass(Attendance.class);

        verify(attendanceRepository).save(captor.capture());

        Attendance saved = captor.getValue();

        assertEquals(EMPLOYEE_ID, saved.getEmployeeId());
        assertEquals(LocalDate.now(ZONE), saved.getDate());
        assertNotNull(saved.getCheckInTime());
        assertNull(saved.getCheckOutTime());

        verify(employeeRestClient).getCurrentEmployee();
    }

    @Test
    void shouldThrowExceptionWhenAlreadyCheckedIn() {

        // Arrange
        mockCurrentEmployee();

        Attendance existing = Attendance.builder()
                .employeeId(EMPLOYEE_ID)
                .date(LocalDate.now(ZONE))
                .checkInTime(LocalTime.of(8, 0))
                .build();

        when(attendanceRepository.findByEmployeeIdAndDate(
                eq(EMPLOYEE_ID), any(LocalDate.class)))
                .thenReturn(Optional.of(existing));

        // Act + Assert
        assertThrows(
                AttendanceException.class,
                () -> attendanceService.checkIn()
        );

        verify(attendanceRepository, never())
                .save(any(Attendance.class));
    }

    // 2. CHECK OUT

    @Test
    void shouldCheckOutSuccessfully() {

        // Arrange
        mockCurrentEmployee();

        Attendance existing = Attendance.builder()
                .employeeId(EMPLOYEE_ID)
                .date(LocalDate.now(ZONE))
                .checkInTime(LocalTime.MIDNIGHT)
                .build();

        when(attendanceRepository.findByEmployeeIdAndDate(
                eq(EMPLOYEE_ID), any(LocalDate.class)))
                .thenReturn(Optional.of(existing));

        when(attendanceRepository.save(any(Attendance.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        AttendanceResponse result = attendanceService.checkOut();

        // Assert
        assertNotNull(result);
        assertNotNull(existing.getCheckOutTime());

        verify(attendanceRepository).save(existing);
        verify(employeeRestClient).getCurrentEmployee();
    }

    @Test
    void shouldThrowExceptionWhenNoCheckInExists() {

        // Arrange
        mockCurrentEmployee();

        when(attendanceRepository.findByEmployeeIdAndDate(
                eq(EMPLOYEE_ID), any(LocalDate.class)))
                .thenReturn(Optional.empty());

        // Act + Assert
        assertThrows(
                AttendanceException.class,
                () -> attendanceService.checkOut()
        );

        verify(attendanceRepository, never())
                .save(any(Attendance.class));
    }

    @Test
    void shouldThrowExceptionWhenAlreadyCheckedOut() {

        // Arrange
        mockCurrentEmployee();

        Attendance existing = Attendance.builder()
                .employeeId(EMPLOYEE_ID)
                .date(LocalDate.now(ZONE))
                .checkInTime(LocalTime.of(8, 0))
                .checkOutTime(LocalTime.of(12, 0))
                .build();

        when(attendanceRepository.findByEmployeeIdAndDate(
                eq(EMPLOYEE_ID), any(LocalDate.class)))
                .thenReturn(Optional.of(existing));

        // Act + Assert
        assertThrows(
                AttendanceException.class,
                () -> attendanceService.checkOut()
        );

        verify(attendanceRepository, never())
                .save(any(Attendance.class));
    }

    @Test
    void shouldThrowExceptionWhenCheckoutBeforeCheckin() {

        // Arrange
        mockCurrentEmployee();

        Attendance existing = Attendance.builder()
                .employeeId(EMPLOYEE_ID)
                .date(LocalDate.now(ZONE))
                .checkInTime(LocalTime.MAX)
                .build();

        when(attendanceRepository.findByEmployeeIdAndDate(
                eq(EMPLOYEE_ID), any(LocalDate.class)))
                .thenReturn(Optional.of(existing));

        // Act + Assert
        assertThrows(
                AttendanceException.class,
                () -> attendanceService.checkOut()
        );

        verify(attendanceRepository, never())
                .save(any(Attendance.class));
    }

    // 3. GET MY ATTENDANCES

    @Test
    void shouldGetMyAttendances() {

        // Arrange
        mockCurrentEmployee();

        Pageable pageable = PageRequest.of(0, 10);

        Page<Attendance> attendancePage =
                new PageImpl<>(List.of());

        when(attendanceRepository.findByEmployeeId(
                EMPLOYEE_ID, pageable))
                .thenReturn(attendancePage);

        // Act
        Page<AttendanceResponse> result =
                attendanceService.getMyAttendances(pageable);

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(employeeRestClient).getCurrentEmployee();

        verify(attendanceRepository)
                .findByEmployeeId(EMPLOYEE_ID, pageable);
    }

    // 4. GET ATTENDANCES BY EMPLOYEE ID

    @Test
    void shouldGetAttendancesByEmployeeId() {

        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        Page<Attendance> attendancePage =
                new PageImpl<>(List.of());

        when(attendanceRepository.findByEmployeeId(
                EMPLOYEE_ID, pageable))
                .thenReturn(attendancePage);

        // Act
        Page<AttendanceResponse> result =
                attendanceService.getAttendancesByEmployeeId(
                        EMPLOYEE_ID, pageable);

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(attendanceRepository)
                .findByEmployeeId(EMPLOYEE_ID, pageable);

        verify(employeeRestClient, never())
                .getCurrentEmployee();
    }

    // 5. GET ALL ATTENDANCES

    @Test
    void shouldGetAllAttendancesWithFilters() {

        // Arrange
        LocalDate date = LocalDate.now(ZONE);

        Pageable pageable = PageRequest.of(0, 10);

        Page<Attendance> attendancePage =
                new PageImpl<>(List.of());

        when(attendanceRepository.findAll(
                any(Specification.class), eq(pageable)))
                .thenReturn(attendancePage);

        // Act
        Page<AttendanceResponse> result =
                attendanceService.getAllAttendances(
                        date, EMPLOYEE_ID, pageable);

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(attendanceRepository).findAll(
                any(Specification.class), eq(pageable));

        verify(employeeRestClient, never())
                .getCurrentEmployee();
    }
}
