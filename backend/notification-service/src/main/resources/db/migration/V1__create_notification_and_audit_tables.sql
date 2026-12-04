-- 1. Table: notifications
CREATE TABLE notifications (
                               id BIGINT AUTO_INCREMENT PRIMARY KEY,

                               recipient_employee_id BIGINT NOT NULL,

                               title VARCHAR(255) NOT NULL,

                               message VARCHAR(1000) NOT NULL,

                               type VARCHAR(255) NOT NULL,

                               is_read BOOLEAN NOT NULL DEFAULT FALSE,

                               created_at DATETIME NOT NULL,

                               INDEX idx_notif_recipient_read (
        recipient_employee_id,
        is_read
    )
);
-- 2. Table: audit_logs
CREATE TABLE audit_logs (
                            id BIGINT AUTO_INCREMENT PRIMARY KEY,

                            event_type VARCHAR(255) NOT NULL,

                            entity_type VARCHAR(255) NOT NULL,

                            entity_id BIGINT NOT NULL,

                            actor_id BIGINT,

                            details TEXT,

                            timestamp DATETIME NOT NULL,

                            INDEX idx_audit_entity (
        entity_type,
        entity_id
    )
);