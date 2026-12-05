package com.hrms.employee.repository;

import com.hrms.employee.entity.Contract;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContractRepository extends JpaRepository<Contract, Long> {

    List<Contract> findByEmployeeId(Long employeeId);
}
