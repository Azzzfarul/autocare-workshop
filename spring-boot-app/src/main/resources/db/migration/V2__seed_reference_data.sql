INSERT INTO service_type (code, name, description, base_price, estimated_minutes) VALUES
    ('OIL-CHANGE', 'Oil & Filter Change', 'Engine oil and oil filter replacement', 45.00, 30),
    ('BRAKE-PADS', 'Brake Pad Replacement', 'Front or rear brake pad replacement', 90.00, 60),
    ('TIRE-ROTATE', 'Tire Rotation', 'Rotate all four tires', 25.00, 20),
    ('BATTERY-CHK', 'Battery Check & Replace', 'Battery health check, replacement if needed', 60.00, 30),
    ('DIAG-SCAN', 'Diagnostic Scan', 'OBD-II diagnostic scan and report', 35.00, 25),
    ('AC-SERVICE', 'A/C System Service', 'Air conditioning inspection and recharge', 80.00, 45);

INSERT INTO mechanic (first_name, last_name, specialization, active) VALUES
    ('Nikola', 'Petrovic', 'GENERAL', TRUE),
    ('Marko', 'Jovanovic', 'ELECTRICAL', TRUE),
    ('Ana', 'Simic', 'DIAGNOSTICS', TRUE),
    ('Stefan', 'Ilic', 'BODYWORK', FALSE);
