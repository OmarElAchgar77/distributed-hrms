package com.example.leaveservice.Repository;

import com.example.leaveservice.Entity.LeaveBalance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {

       Optional<LeaveBalance> findByEmployeeIdAndYear(Long employeeId, Integer year);

       boolean existsByEmployeeId(Long employeeId);

       boolean existsByEmployeeIdAndYear(Long employeeId, Integer year);
}