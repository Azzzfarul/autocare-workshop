-- Module 4: Parts Inventory & Procurement (all new; the base app has no inventory).
-- Used by the MySQL profile. The default H2 profile builds the schema from the JPA entities.

CREATE TABLE supplier (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    contact_person  VARCHAR(100),
    phone           VARCHAR(30),
    email           VARCHAR(120),
    lead_time_days  INT          NOT NULL DEFAULT 3,
    CONSTRAINT uk_supplier_name UNIQUE (name)
);

CREATE TABLE part (
    id                     BIGINT AUTO_INCREMENT PRIMARY KEY,
    part_number            VARCHAR(40)    NOT NULL,
    name                   VARCHAR(120)   NOT NULL,
    category               VARCHAR(30)    NOT NULL,
    unit_cost              DECIMAL(10, 2) NOT NULL,
    selling_price          DECIMAL(10, 2) NOT NULL,
    quantity_on_hand       INT            NOT NULL DEFAULT 0,
    reorder_level          INT            NOT NULL,
    reorder_quantity       INT            NOT NULL,
    universal              BOOLEAN        NOT NULL DEFAULT FALSE,
    preferred_supplier_id  BIGINT,
    CONSTRAINT uk_part_number UNIQUE (part_number),
    CONSTRAINT fk_part_supplier FOREIGN KEY (preferred_supplier_id) REFERENCES supplier (id)
);

CREATE TABLE part_compatibility (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    part_id    BIGINT      NOT NULL,
    make       VARCHAR(50) NOT NULL,
    model      VARCHAR(50) NOT NULL,
    year_from  INT         NOT NULL,
    year_to    INT         NOT NULL,
    CONSTRAINT fk_compat_part FOREIGN KEY (part_id) REFERENCES part (id)
);

CREATE TABLE stock_movement (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    part_id          BIGINT      NOT NULL,
    type             VARCHAR(30) NOT NULL,
    quantity_change  INT         NOT NULL,
    balance_after    INT         NOT NULL,
    reference        VARCHAR(60),
    created_at       TIMESTAMP   NOT NULL,
    CONSTRAINT fk_movement_part FOREIGN KEY (part_id) REFERENCES part (id)
);

CREATE TABLE work_order_part (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    work_order_id  BIGINT         NOT NULL,
    part_id        BIGINT         NOT NULL,
    quantity       INT            NOT NULL,
    unit_price     DECIMAL(10, 2) NOT NULL,
    used_at        TIMESTAMP      NOT NULL,
    CONSTRAINT fk_wop_work_order FOREIGN KEY (work_order_id) REFERENCES work_order (id),
    CONSTRAINT fk_wop_part FOREIGN KEY (part_id) REFERENCES part (id)
);

CREATE TABLE purchase_order (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    po_number      VARCHAR(20)  NOT NULL,
    supplier_id    BIGINT       NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    notes          VARCHAR(500),
    created_at     TIMESTAMP    NOT NULL,
    ordered_at     TIMESTAMP,
    expected_date  DATE,
    received_at    TIMESTAMP,
    CONSTRAINT uk_po_number UNIQUE (po_number),
    CONSTRAINT fk_po_supplier FOREIGN KEY (supplier_id) REFERENCES supplier (id)
);

CREATE TABLE purchase_order_line (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    purchase_order_id  BIGINT         NOT NULL,
    part_id            BIGINT         NOT NULL,
    quantity_ordered   INT            NOT NULL,
    quantity_received  INT            NOT NULL DEFAULT 0,
    unit_cost          DECIMAL(10, 2) NOT NULL,
    CONSTRAINT fk_pol_po FOREIGN KEY (purchase_order_id) REFERENCES purchase_order (id),
    CONSTRAINT fk_pol_part FOREIGN KEY (part_id) REFERENCES part (id)
);

CREATE TABLE goods_receipt (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    purchase_order_line_id  BIGINT      NOT NULL,
    quantity_received       INT         NOT NULL,
    delivery_note           VARCHAR(60),
    received_at             TIMESTAMP   NOT NULL,
    CONSTRAINT fk_gr_line FOREIGN KEY (purchase_order_line_id) REFERENCES purchase_order_line (id)
);

CREATE INDEX idx_movement_part ON stock_movement (part_id);
CREATE INDEX idx_wop_work_order ON work_order_part (work_order_id);
CREATE INDEX idx_po_status ON purchase_order (status);
