package com.example.leaveservice.Repository;

import com.example.leaveservice.Entity.BalanceHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BalanceHistoryRepository extends JpaRepository<BalanceHistory, Long> {

    List<BalanceHistory> findByLeaveBalance_EmployeeIdOrderByDateDesc(Long employeeId);
}