package com.hrms.payroll.repository;

import com.hrms.payroll.entity.PayrollAbsence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PayrollAbsenceRepository extends JpaRepository<PayrollAbsence, Long> {
    Optional<PayrollAbsence> findBySourceTypeAndSourceRecordId(String sourceType, String sourceRecordId);

    List<PayrollAbsence> findByEmployeeIdAndActiveTrueAndPaidFalseAndDeductionEligibleTrue(Long employeeId);
}
