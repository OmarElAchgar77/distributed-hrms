package com.example.leaveservice.Repository;

import com.example.leaveservice.Entity.Absence;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Range;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Set;

@Repository
public interface AbsenceRepository extends JpaRepository<Absence, Long> {
    boolean existsByEmployeeIdAndStartDateAndEndDate(Long employeeId, LocalDate startDate, LocalDate endDate);

        Page<Absence> findByEmployeeId(Long employeeIdm, Pageable pageable);

        @Query("SELECT ab.employeeId FROM Absence ab WHERE ab.startDate <= :date AND ab.endDate >= :date")
        Set<Long> findEmployeeIdsAbsentOnDate(@Param("date") LocalDate date);

}