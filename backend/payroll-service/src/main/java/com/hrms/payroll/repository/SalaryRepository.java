package com.hrms.payroll.repository;

import com.hrms.payroll.entity.Salary;
import com.hrms.payroll.entity.SalaryStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface SalaryRepository extends JpaRepository<Salary, Long> {
    List<Salary> findByEmployeeId(Long employeeId);

    @Query("select s from Salary s where s.status = :status and s.startDate <= :periodEnd " +
           "and (s.endDate is null or s.endDate >= :periodStart) order by s.employeeId, s.startDate desc")
    List<Salary> findApplicable(@Param("status") SalaryStatus status,
                                @Param("periodStart") LocalDate periodStart,
                                @Param("periodEnd") LocalDate periodEnd);
}
