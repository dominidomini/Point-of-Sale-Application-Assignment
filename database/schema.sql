-- POS Database Schema (PostgreSQL)
-- Create DB first:  CREATE DATABASE pos_db;  then connect to it and run this file.
 
DROP TABLE IF EXISTS payments, sale_items, sales, products, attendants CASCADE;
 
CREATE TABLE attendants (
    attendant_id  SERIAL PRIMARY KEY,
    full_name     VARCHAR(100) NOT NULL,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
 
CREATE TABLE products (
    product_id    SERIAL PRIMARY KEY,
    sku           VARCHAR(30)   NOT NULL UNIQUE,
    name          VARCHAR(120)  NOT NULL,
    description   TEXT,
    unit_price    NUMERIC(12,2) NOT NULL CHECK (unit_price >= 0),
    stock_qty     INTEGER       NOT NULL DEFAULT 0 CHECK (stock_qty >= 0),
    is_active     BOOLEAN       NOT NULL DEFAULT TRUE,   -- soft delete
    created_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);
 
CREATE TABLE sales (
    sale_id       SERIAL PRIMARY KEY,
    attendant_id  INTEGER       NOT NULL REFERENCES attendants(attendant_id),
    sale_date     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total_amount  NUMERIC(12,2) NOT NULL CHECK (total_amount >= 0)
);
 
CREATE TABLE sale_items (
    sale_item_id  SERIAL PRIMARY KEY,
    sale_id       INTEGER       NOT NULL REFERENCES sales(sale_id) ON DELETE CASCADE,
    product_id    INTEGER       NOT NULL REFERENCES products(product_id),
    quantity      INTEGER       NOT NULL CHECK (quantity > 0),
    unit_price    NUMERIC(12,2) NOT NULL CHECK (unit_price >= 0),  -- price snapshot at sale time
    line_total    NUMERIC(12,2) NOT NULL CHECK (line_total >= 0),
    UNIQUE (sale_id, product_id)
);
 
CREATE TABLE payments (
    payment_id    SERIAL PRIMARY KEY,
    sale_id       INTEGER       NOT NULL UNIQUE REFERENCES sales(sale_id) ON DELETE CASCADE,  -- UNIQUE = one payment per sale
    method        VARCHAR(10)   NOT NULL CHECK (method IN ('CASH','MPESA','CARD')),
    amount_paid   NUMERIC(12,2) NOT NULL CHECK (amount_paid >= 0),
    change_given  NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (change_given >= 0),
    reference_no  VARCHAR(50),
    paid_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);
 
CREATE INDEX idx_products_name  ON products (LOWER(name));
CREATE INDEX idx_sales_date     ON sales (sale_date);
CREATE INDEX idx_items_sale     ON sale_items (sale_id);
 
-- Sample data (password_hash is a placeholder; real hashing comes in a later step)
INSERT INTO attendants (full_name, username, password_hash)
VALUES ('Default Attendant', 'attendant1', 'CHANGE_ME');
 
INSERT INTO products (sku, name, unit_price, stock_qty) VALUES
 ('SKU-001', 'Bread 400g',   60.00, 50),
 ('SKU-002', 'Milk 500ml',   65.00, 80),
 ('SKU-003', 'Sugar 1kg',   180.00, 40),
 ('SKU-004', 'Cooking Oil 1L', 320.00, 25);
 