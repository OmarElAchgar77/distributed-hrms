package com.hrms.employee.repository;

import com.hrms.employee.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.Collection;
import java.util.List;

import java.util.Optional;

public interface EmployeeRepository extends 
                                    JpaRepository<Employee, Long>,
                                     JpaSpecificationExecutor<Employee> {

    Optional<Employee> findByEmployeeNumber(String employeeNumber);

    Optional<Employee> findByEmail(String email);

    boolean existsByEmployeeNumber(String employeeNumber);

    boolean existsByEmail(String email);

    boolean existsByKeycloakId(String keycloakId);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByEmployeeNumberAndIdNot(String employeeNumber, Long id);

    Optional<Employee> findByKeycloakId(String keycloakId);

    List<Employee> findByDepartmentId(Long departmentId);

    List<Employee> findAllByKeycloakIdInOrderByIdAsc(
            Collection<String> keycloakIds);
}
