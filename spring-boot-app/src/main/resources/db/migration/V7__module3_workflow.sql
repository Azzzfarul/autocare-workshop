ALTER TABLE work_order ADD COLUMN version BIGINT DEFAULT 0;
ALTER TABLE work_order ADD COLUMN workflow_state LONGTEXT;
CREATE INDEX idx_work_order_mechanic ON work_order (mechanic_id);

CREATE TABLE mechanic_identity (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(120) NOT NULL UNIQUE,
    mechanic_id BIGINT NOT NULL,
    can_inspect BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_mechanic_identity_mechanic FOREIGN KEY (mechanic_id) REFERENCES mechanic(id)
);
