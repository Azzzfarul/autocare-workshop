-- Module 1: logins and roles. customer_id is null for staff accounts.
CREATE TABLE user_account (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    email          VARCHAR(120) NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,
    role           VARCHAR(20)  NOT NULL,
    enabled        BOOLEAN      NOT NULL DEFAULT TRUE,
    customer_id    BIGINT,
    created_at     TIMESTAMP    NOT NULL,
    CONSTRAINT uk_user_account_email UNIQUE (email),
    CONSTRAINT uk_user_account_customer UNIQUE (customer_id),
    CONSTRAINT fk_user_account_customer FOREIGN KEY (customer_id) REFERENCES customer (id)
);
