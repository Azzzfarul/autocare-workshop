CREATE TABLE customer (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    first_name    VARCHAR(50)  NOT NULL,
    last_name     VARCHAR(50)  NOT NULL,
    email         VARCHAR(120) NOT NULL,
    phone         VARCHAR(30)  NOT NULL,
    address       VARCHAR(200),
    created_at    TIMESTAMP    NOT NULL,
    CONSTRAINT uk_customer_email UNIQUE (email)
);

CREATE TABLE vehicle (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id    BIGINT       NOT NULL,
    make           VARCHAR(50)  NOT NULL,
    model          VARCHAR(50)  NOT NULL,
    model_year     INT          NOT NULL,
    vin            VARCHAR(17)  NOT NULL,
    license_plate  VARCHAR(15)  NOT NULL,
    created_at     TIMESTAMP    NOT NULL,
    CONSTRAINT uk_vehicle_vin UNIQUE (vin),
    CONSTRAINT uk_vehicle_plate UNIQUE (license_plate),
    CONSTRAINT fk_vehicle_customer FOREIGN KEY (customer_id) REFERENCES customer (id)
);

CREATE TABLE mechanic (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    first_name      VARCHAR(50) NOT NULL,
    last_name       VARCHAR(50) NOT NULL,
    specialization  VARCHAR(30) NOT NULL,
    active          BOOLEAN     NOT NULL DEFAULT TRUE
);

CREATE TABLE service_type (
    id                     BIGINT AUTO_INCREMENT PRIMARY KEY,
    code                   VARCHAR(30)    NOT NULL,
    name                   VARCHAR(100)   NOT NULL,
    description            VARCHAR(500),
    base_price             DECIMAL(10, 2) NOT NULL,
    estimated_minutes      INT            NOT NULL,
    CONSTRAINT uk_service_type_code UNIQUE (code)
);

CREATE TABLE work_order (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id    BIGINT      NOT NULL,
    mechanic_id   BIGINT,
    status        VARCHAR(20) NOT NULL,
    notes         VARCHAR(1000),
    created_at    TIMESTAMP   NOT NULL,
    started_at    TIMESTAMP,
    completed_at  TIMESTAMP,
    CONSTRAINT fk_work_order_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicle (id),
    CONSTRAINT fk_work_order_mechanic FOREIGN KEY (mechanic_id) REFERENCES mechanic (id)
);

CREATE TABLE work_order_item (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    work_order_id   BIGINT         NOT NULL,
    service_type_id BIGINT         NOT NULL,
    quantity        INT            NOT NULL,
    unit_price      DECIMAL(10, 2) NOT NULL,
    line_total      DECIMAL(10, 2) NOT NULL,
    CONSTRAINT fk_woi_work_order FOREIGN KEY (work_order_id) REFERENCES work_order (id),
    CONSTRAINT fk_woi_service_type FOREIGN KEY (service_type_id) REFERENCES service_type (id)
);

CREATE TABLE invoice (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    work_order_id  BIGINT         NOT NULL,
    issued_at      TIMESTAMP      NOT NULL,
    total_amount   DECIMAL(10, 2) NOT NULL,
    paid           BOOLEAN        NOT NULL DEFAULT FALSE,
    paid_at        TIMESTAMP,
    CONSTRAINT uk_invoice_work_order UNIQUE (work_order_id),
    CONSTRAINT fk_invoice_work_order FOREIGN KEY (work_order_id) REFERENCES work_order (id)
);

CREATE INDEX idx_vehicle_customer ON vehicle (customer_id);
CREATE INDEX idx_work_order_status ON work_order (status);
CREATE INDEX idx_work_order_vehicle ON work_order (vehicle_id);
