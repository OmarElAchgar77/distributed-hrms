CREATE TABLE onboarding_file (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    proposal_id BIGINT NOT NULL UNIQUE,
    created_employee_id BIGINT,
    created_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    completed_steps TEXT,
    FOREIGN KEY (proposal_id) REFERENCES recruitment_proposal(id)
);