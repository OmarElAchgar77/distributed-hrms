CREATE TABLE application (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    candidate_id BIGINT NOT NULL,
    job_offer_id BIGINT NOT NULL,
    submitted_at DATE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    FOREIGN KEY (candidate_id) REFERENCES candidate(id),
    FOREIGN KEY (job_offer_id) REFERENCES job_offer(id),
    CONSTRAINT uk_application UNIQUE (candidate_id, job_offer_id)
);