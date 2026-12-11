-- Reference only. Spring Boot creates these tables automatically (spring.jpa.hibernate.ddl-auto=update).
CREATE DATABASE IF NOT EXISTS invoice_db;
USE invoice_db;

CREATE TABLE invoice (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    file_name      VARCHAR(255),
    file_hash      VARCHAR(64),
    vendor_name    VARCHAR(255),
    invoice_number VARCHAR(255),
    invoice_date   DATE,
    due_date       DATE,
    currency       VARCHAR(10),
    subtotal       DECIMAL(19,2),
    tax            DECIMAL(19,2),
    total          DECIMAL(19,2),
    status         VARCHAR(20),
    confidence     VARCHAR(20),
    issues         VARCHAR(3000),
    created_at     DATETIME,
    INDEX idx_file_hash (file_hash),
    INDEX idx_vendor_number (vendor_name, invoice_number)
);

CREATE TABLE line_item (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_id  BIGINT,
    description VARCHAR(500),
    quantity    DECIMAL(19,2),
    unit_price  DECIMAL(19,2),
    amount      DECIMAL(19,2),
    FOREIGN KEY (invoice_id) REFERENCES invoice(id) ON DELETE CASCADE
);
