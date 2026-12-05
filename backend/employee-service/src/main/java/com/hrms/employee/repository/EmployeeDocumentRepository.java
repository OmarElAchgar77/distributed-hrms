package com.hrms.employee.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hrms.employee.entity.EmployeeDocument;

public interface EmployeeDocumentRepository
        extends JpaRepository<EmployeeDocument, Long> {

    List<EmployeeDocument> findByEmployee_Id(Long employeeId);
}
