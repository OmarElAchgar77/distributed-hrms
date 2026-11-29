CREATE TABLE candidate (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    keycloak_id VARCHAR(100) NOT NULL UNIQUE,
    last_name VARCHAR(100) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    phone VARCHAR(30),
    education VARCHAR(200),
    cv_url VARCHAR(500),
    cover_letter_url VARCHAR(500)
);

CREATE TABLE degree (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    candidate_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    institution VARCHAR(200),
    graduation_year INT,
    FOREIGN KEY (candidate_id) REFERENCES candidate(id) ON DELETE CASCADE
);

CREATE TABLE work_experience (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    candidate_id BIGINT NOT NULL,
    job_title VARCHAR(150) NOT NULL,
    company VARCHAR(150),
    start_date DATE,
    end_date DATE,
    description TEXT,
    FOREIGN KEY (candidate_id) REFERENCES candidate(id) ON DELETE CASCADE
);

CREATE TABLE candidate_skill (
    candidate_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    PRIMARY KEY (candidate_id, skill_id),
    FOREIGN KEY (candidate_id) REFERENCES candidate(id) ON DELETE CASCADE,
    FOREIGN KEY (skill_id) REFERENCES skill(id)
);