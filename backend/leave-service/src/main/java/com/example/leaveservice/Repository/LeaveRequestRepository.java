package com.example.leaveservice.Repository;

import com.example.leaveservice.Entity.Enums.LeaveStatus;
import com.example.leaveservice.Entity.LeaveRequest;
import feign.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Set;

@Repository
public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    // Get requests of one employee
    Page<LeaveRequest> findByEmployeeIdOrderByRequestDateDesc(
            Long employeeId, Pageable pageable
            );

    // Get all requests
    Page<LeaveRequest> findAllByOrderByRequestDateDesc(Pageable pageable);

    Page<LeaveRequest> findByEmployeeIdInOrderByRequestDateDesc(
            Collection<Long> employeeIds, Pageable pageable
    );
    Boolean existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long employeeId,
            Collection<LeaveStatus> blockingStatuses,
            LocalDate endDate,
            LocalDate startDate
    );

    @Query("""
    SELECT COUNT(l) > 0
    FROM LeaveRequest l
    WHERE l.employeeId = :employeeId
    AND l.status = :status
    AND l.startDate <= :date
    AND l.endDate >= :date
""")
    boolean hasApprovedLeave(
            @Param("employeeId") Long employeeId,
            @Param("date") LocalDate date,
            @Param("status") LeaveStatus status
    );

    @Query("SELECT l.employeeId FROM LeaveRequest l WHERE :date BETWEEN l.startDate AND l.endDate AND l.status = :status")
    Set<Long> findEmployeeIdsOnApprovedLeave(@Param("date") LocalDate date, @Param("status") LeaveStatus status);

}