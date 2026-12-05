package com.hrms.payroll.repository;

import com.hrms.payroll.entity.PayrollRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.YearMonth;
import java.util.Optional;

public interface PayrollRunRepository extends JpaRepository<PayrollRun, Long> {
    boolean existsByPeriod(YearMonth period);
    Optional<PayrollRun> findByPeriod(YearMonth period);
}
