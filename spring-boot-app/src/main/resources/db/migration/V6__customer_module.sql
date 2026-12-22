-- Module 1: expiry alerts, owner changes after a JPJ transfer, mileage log.
ALTER TABLE vehicle
    ADD COLUMN road_tax_expiry DATE,
    ADD COLUMN insurance_expiry DATE;

CREATE TABLE ownership_transfer (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id        BIGINT       NOT NULL,
    from_customer_id  BIGINT       NOT NULL,
    to_customer_id    BIGINT       NOT NULL,
    jpj_reference     VARCHAR(50)  NOT NULL,
    transfer_date     DATE         NOT NULL,
    recorded_by       VARCHAR(120) NOT NULL,
    created_at        TIMESTAMP    NOT NULL,
    CONSTRAINT fk_transfer_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicle (id),
    CONSTRAINT fk_transfer_from FOREIGN KEY (from_customer_id) REFERENCES customer (id),
    CONSTRAINT fk_transfer_to FOREIGN KEY (to_customer_id) REFERENCES customer (id)
);

CREATE TABLE mileage_reading (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id    BIGINT  NOT NULL,
    reading_km    INT     NOT NULL,
    reading_date  DATE    NOT NULL,
    note          VARCHAR(200),
    is_service    BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_mileage_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicle (id)
);
