--liquibase formatted sql

--changeset cursor:011-order-number
ALTER TABLE orders ADD COLUMN order_number VARCHAR(48) UNIQUE;
UPDATE orders SET order_number = 'ORD-' || to_char(created_at, 'YYYYMMDD') || '-' || (10000 + floor(random() * 90000)::int) WHERE order_number IS NULL;
ALTER TABLE orders ALTER COLUMN order_number SET NOT NULL;

