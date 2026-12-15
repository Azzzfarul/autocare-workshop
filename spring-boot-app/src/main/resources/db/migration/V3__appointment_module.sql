CREATE TABLE service_bays (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    bay_type VARCHAR(100) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE appointments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    service_type_id BIGINT NOT NULL,
    mechanic_id BIGINT,
    bay_id BIGINT NOT NULL,
    appointment_date DATE NOT NULL,
    time_slot VARCHAR(20) NOT NULL,
    status VARCHAR(40) NOT NULL,
    reminder_sent BOOLEAN NOT NULL DEFAULT FALSE,
    notes VARCHAR(500),
    work_order_id BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_appt_customer FOREIGN KEY (customer_id) REFERENCES customers(id),
    CONSTRAINT fk_appt_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
    CONSTRAINT fk_appt_service FOREIGN KEY (service_type_id) REFERENCES service_types(id),
    CONSTRAINT fk_appt_mechanic FOREIGN KEY (mechanic_id) REFERENCES mechanics(id),
    CONSTRAINT fk_appt_bay FOREIGN KEY (bay_id) REFERENCES service_bays(id)
);

CREATE TABLE walk_in_queue (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    queue_number VARCHAR(20) NOT NULL,
    customer_name VARCHAR(120) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    vehicle_plate VARCHAR(30) NOT NULL,
    service_type_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL,
    check_in_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_walkin_service FOREIGN KEY (service_type_id) REFERENCES service_types(id)
);

INSERT INTO service_bays (name, bay_type, active) VALUES
('Bay 1', 'General Service & Oil Change', TRUE),
('Bay 2', 'Brakes & Suspension', TRUE),
('Bay 3', 'Engine Diagnostics & Electrical', TRUE);