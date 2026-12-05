package com.example.leaveservice.Repository;

import com.example.leaveservice.Entity.Attendance;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.criteria.Predicate;

public class AttendanceSpecification {

    public static Specification<Attendance> filter(
            LocalDate date,
            Long employeeId) {

        return (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (date != null) {
                predicates.add(
                        cb.equal(root.get("date"), date)
                );
            }

            if (employeeId != null) {
                predicates.add(
                        cb.equal(root.get("employeeId"), employeeId)
                );
            }

            return cb.and(
                    predicates.toArray(new Predicate[0])
            );
        };
    }
}