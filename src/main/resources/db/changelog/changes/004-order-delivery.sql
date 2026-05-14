--liquibase formatted sql

--changeset cursor:013-order-delivery
ALTER TABLE orders ADD COLUMN phone VARCHAR(20);
ALTER TABLE orders ADD COLUMN delivery_type VARCHAR(20);
ALTER TABLE orders ADD COLUMN delivery_address VARCHAR(500);
UPDATE orders SET phone = '+375291111111', delivery_type = 'PICKUP' WHERE phone IS NULL;
ALTER TABLE orders ALTER COLUMN phone SET NOT NULL;
ALTER TABLE orders ALTER COLUMN delivery_type SET NOT NULL;
