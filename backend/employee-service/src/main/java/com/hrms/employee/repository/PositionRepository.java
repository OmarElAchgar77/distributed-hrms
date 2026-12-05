package com.hrms.employee.repository;

import com.hrms.employee.entity.Position;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PositionRepository extends JpaRepository<Position, Long> {

    Optional<Position> findByTitle(String title);
}
