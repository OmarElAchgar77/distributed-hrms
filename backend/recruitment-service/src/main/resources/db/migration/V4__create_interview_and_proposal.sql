CREATE TABLE interview (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL,
    interviewer_id BIGINT,
    interview_date DATE NOT NULL,
    interview_time TIME NOT NULL,
    location VARCHAR(200),
    video_link VARCHAR(500),
    instructions TEXT,
    result VARCHAR(50),
    evaluation TEXT,
    comments TEXT,
    FOREIGN KEY (application_id) REFERENCES application(id)
);

CREATE TABLE recruitment_proposal (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL UNIQUE,
    proposed_salary DECIMAL(12,2) NOT NULL,
    planned_start_date DATE,
    sent_date DATE,
    response_date DATE,
    response VARCHAR(20),
    FOREIGN KEY (application_id) REFERENCES application(id)
);