-- V1__init.sql : Schéma initial MySQL pour leave-service
-- 1. Table : leave_request
CREATE TABLE leave_request (
                               id BIGINT AUTO_INCREMENT PRIMARY KEY,
                               employee_id BIGINT,
                               request_date DATE,
                               start_date DATE,
                               end_date DATE,
                               leave_type VARCHAR(50),
                               reason VARCHAR(255),
                               status VARCHAR(50),
                               decision_date DATE,
                               decision_comment VARCHAR(255),
                               validated_by_employee_id BIGINT,
                               version BIGINT DEFAULT 0
) ENGINE=InnoDB;

-- 2. Table : absence
CREATE TABLE absence (
                         id BIGINT AUTO_INCREMENT PRIMARY KEY,
                         employee_id BIGINT NOT NULL,
                         start_date DATE NOT NULL,
                         end_date DATE NOT NULL,
                         absence_type VARCHAR(50) NOT NULL,
                         justification VARCHAR(255),
                         leave_request_id BIGINT UNIQUE,
                         CONSTRAINT fk_absence_leave_request
                             FOREIGN KEY (leave_request_id) REFERENCES leave_request(id)
) ENGINE=InnoDB;

-- 3. Table : attendance
CREATE TABLE attendance (
                            id BIGINT AUTO_INCREMENT PRIMARY KEY,
                            employee_id BIGINT NOT NULL,
                            date DATE NOT NULL,
                            check_in_time TIME,
                            check_out_time TIME,
                            work_duration DOUBLE,
                            version BIGINT DEFAULT 0,
                            CONSTRAINT uk_attendance_employee_date UNIQUE (employee_id, date)
) ENGINE=InnoDB;

-- 4. Table : leave_balance
CREATE TABLE leave_balance (
                               id BIGINT AUTO_INCREMENT PRIMARY KEY,
                               employee_id BIGINT NOT NULL,
                               leave_year INT NOT NULL,
                               annual_entitlement DOUBLE NOT NULL,
                               days_used DOUBLE NOT NULL DEFAULT 0.0,
                               remaining_balance DOUBLE NOT NULL,
                               version BIGINT DEFAULT 0,
                               CONSTRAINT uk_leave_balance_employee_year UNIQUE (employee_id, leave_year)
) ENGINE=InnoDB;

-- 5. Table : balance_history
CREATE TABLE balance_history (
                                 id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                 date DATE NOT NULL,
                                 variation DOUBLE NOT NULL,
                                 reason VARCHAR(255),
                                 leave_balance_id BIGINT NOT NULL,
                                 CONSTRAINT fk_balance_history_leave_balance
                                     FOREIGN KEY (leave_balance_id) REFERENCES leave_balance(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE INDEX idx_leave_request_employee ON leave_request(employee_id);
CREATE INDEX idx_absence_employee ON absence(employee_id);
CREATE INDEX idx_balance_history_balance ON balance_history(leave_balance_id);
