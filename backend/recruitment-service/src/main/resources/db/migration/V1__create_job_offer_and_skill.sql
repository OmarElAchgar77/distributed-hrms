CREATE TABLE skill (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    label VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE job_offer (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    category VARCHAR(100),
    education_level VARCHAR(20),
    required_experience VARCHAR(100),
    duration VARCHAR(100),
    number_of_positions INT,
    deadline DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    created_by_id BIGINT,
    manager_id BIGINT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE job_offer_skill (
    job_offer_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    PRIMARY KEY (job_offer_id, skill_id),
    FOREIGN KEY (job_offer_id) REFERENCES job_offer(id) ON DELETE CASCADE,
    FOREIGN KEY (skill_id) REFERENCES skill(id)
);