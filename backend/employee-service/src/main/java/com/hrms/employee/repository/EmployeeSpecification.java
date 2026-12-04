package com.hrms.employee.repository;

import com.hrms.employee.entity.Employee;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class EmployeeSpecification {

    public static Specification<Employee> withFilters(
            String search,
            Long departmentId,
            Long positionId,
            Boolean active,
            Long managerId) {

        return (root, query, criteriaBuilder) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (search != null && !search.isBlank()) {

                String searchPattern =
                        "%" + search.trim().toLowerCase(Locale.ROOT) + "%";

                Predicate firstName = criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("firstName")),
                        searchPattern
                );

                Predicate lastName = criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("lastName")),
                        searchPattern
                );

                Predicate email = criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("email")),
                        searchPattern
                );

                Predicate employeeNumber = criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("employeeNumber")),
                        searchPattern
                );

                predicates.add(criteriaBuilder.or(
                        firstName,
                        lastName,
                        email,
                        employeeNumber
                ));
            }

            if (departmentId != null) {
                predicates.add(criteriaBuilder.equal(
                        root.get("department").get("id"),
                        departmentId
                ));
            }

            if (positionId != null) {
                predicates.add(criteriaBuilder.equal(
                        root.get("position").get("id"),
                        positionId
                ));
            }

            if (active != null) {
                predicates.add(criteriaBuilder.equal(
                        root.get("active"),
                        active
                ));
            }

            // Restrict MANAGER results to their direct team.
            if (managerId != null) {
                predicates.add(criteriaBuilder.equal(
                        root.get("manager").get("id"),
                        managerId
                ));
            }

            return criteriaBuilder.and(
                    predicates.toArray(new Predicate[0])
            );
        };
    }
}