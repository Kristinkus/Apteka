--liquibase formatted sql

--changeset cursor:001
CREATE TABLE roles (id BIGSERIAL PRIMARY KEY, name VARCHAR(20) UNIQUE NOT NULL, created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP);
CREATE TABLE users (id BIGSERIAL PRIMARY KEY, email VARCHAR(255) UNIQUE NOT NULL, password_hash VARCHAR(255) NOT NULL, full_name VARCHAR(255) NOT NULL, created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP);
CREATE TABLE user_roles (user_id BIGINT NOT NULL, role_id BIGINT NOT NULL, PRIMARY KEY (user_id, role_id));
CREATE TABLE pharmacies (id BIGSERIAL PRIMARY KEY, name VARCHAR(255) NOT NULL, address VARCHAR(255) NOT NULL, phone VARCHAR(50) NOT NULL, latitude DOUBLE PRECISION NOT NULL, longitude DOUBLE PRECISION NOT NULL, created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP);
CREATE TABLE drugs (id BIGSERIAL PRIMARY KEY, trade_name VARCHAR(255) NOT NULL, active_ingredient VARCHAR(255) NOT NULL, form VARCHAR(100) NOT NULL, dosage VARCHAR(100) NOT NULL, manufacturer VARCHAR(255) NOT NULL, prescription_required BOOLEAN NOT NULL, created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP);
CREATE TABLE stock_items (id BIGSERIAL PRIMARY KEY, pharmacy_id BIGINT NOT NULL, drug_id BIGINT NOT NULL, price DECIMAL(10,2) NOT NULL, quantity INT NOT NULL, created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP);
CREATE TABLE orders (id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL, pharmacy_id BIGINT NOT NULL, status VARCHAR(30) NOT NULL, created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP);
CREATE TABLE order_items (id BIGSERIAL PRIMARY KEY, order_id BIGINT NOT NULL, stock_item_id BIGINT NOT NULL, quantity INT NOT NULL, item_price DECIMAL(10,2) NOT NULL, created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP);
CREATE TABLE refresh_tokens (id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL, token VARCHAR(255) UNIQUE NOT NULL, expires_at TIMESTAMPTZ NOT NULL, created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP);

ALTER TABLE user_roles ADD CONSTRAINT fk_user_roles_users FOREIGN KEY (user_id) REFERENCES users(id);
ALTER TABLE user_roles ADD CONSTRAINT fk_user_roles_roles FOREIGN KEY (role_id) REFERENCES roles(id);
ALTER TABLE stock_items ADD CONSTRAINT fk_stock_pharmacy FOREIGN KEY (pharmacy_id) REFERENCES pharmacies(id);
ALTER TABLE stock_items ADD CONSTRAINT fk_stock_drug FOREIGN KEY (drug_id) REFERENCES drugs(id);
ALTER TABLE orders ADD CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users(id);
ALTER TABLE orders ADD CONSTRAINT fk_orders_pharmacy FOREIGN KEY (pharmacy_id) REFERENCES pharmacies(id);
ALTER TABLE order_items ADD CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders(id);
ALTER TABLE order_items ADD CONSTRAINT fk_order_items_stock FOREIGN KEY (stock_item_id) REFERENCES stock_items(id);
ALTER TABLE refresh_tokens ADD CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users(id);

--changeset cursor:002
INSERT INTO roles(name) VALUES ('USER'), ('ADMIN');
INSERT INTO pharmacies(name, address, phone, latitude, longitude) VALUES ('Аптека 1', 'Минск, пр. Победителей, 1', '+375291111111', 53.90454, 27.56152);
INSERT INTO pharmacies(name, address, phone, latitude, longitude) VALUES ('Аптека 2', 'Минск, ул. Сурганова, 10', '+375292222222', 53.92713, 27.60513);
INSERT INTO drugs(trade_name, active_ingredient, form, dosage, manufacturer, prescription_required) VALUES ('Нурофен', 'Ибупрофен', 'Таблетки', '200 мг', 'Reckitt', false);
INSERT INTO drugs(trade_name, active_ingredient, form, dosage, manufacturer, prescription_required) VALUES ('Амоксиклав', 'Амоксициллин', 'Таблетки', '625 мг', 'Sandoz', true);
INSERT INTO stock_items(pharmacy_id, drug_id, price, quantity) VALUES (1, 1, 9.99, 50), (2, 1, 8.49, 25);
