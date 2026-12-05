package com.hrms.payroll.repository;

import com.hrms.payroll.entity.Payslip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PayslipRepository extends JpaRepository<Payslip, Long> {
    List<Payslip> findByPayrollRun_IdOrderByEmployeeIdAsc(Long payrollId);
    List<Payslip> findByEmployeeIdOrderByPeriodDesc(Long employeeId);
    List<Payslip> findByEmployeeIdAndStatusOrderByPeriodDesc(Long employeeId, com.hrms.payroll.entity.PayslipStatus status);

    @Modifying
    @Query("update Payslip p set p.status = com.hrms.payroll.entity.PayslipStatus.VALIDATED where p.payrollRun.id = :payrollId")
    int validateAllForPayroll(@Param("payrollId") Long payrollId);

    @Modifying
    @Query("update Payslip p set p.status = com.hrms.payroll.entity.PayslipStatus.SENT where p.payrollRun.id = :payrollId")
    int sendAllForPayroll(@Param("payrollId") Long payrollId);
}
