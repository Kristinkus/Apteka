--liquibase formatted sql

--changeset cursor:003-pharmacy-users
CREATE TABLE pharmacy_users (id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL, pharmacy_id BIGINT NOT NULL, created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP);
ALTER TABLE pharmacy_users ADD CONSTRAINT fk_pharmacy_users_user FOREIGN KEY (user_id) REFERENCES users(id);
ALTER TABLE pharmacy_users ADD CONSTRAINT fk_pharmacy_users_pharmacy FOREIGN KEY (pharmacy_id) REFERENCES pharmacies(id);

--changeset cursor:004-add-pharmacy-role
INSERT INTO roles(name) SELECT 'PHARMACY' WHERE NOT EXISTS (SELECT 1 FROM roles WHERE name = 'PHARMACY');

--changeset cursor:005-seed-10-drugs
INSERT INTO drugs(trade_name, active_ingredient, form, dosage, manufacturer, prescription_required) VALUES
('Парацетамол', 'Парацетамол', 'Таблетки', '500 мг', 'Фармстандарт', false),
('Аспирин', 'Ацетилсалициловая кислота', 'Таблетки', '500 мг', 'Bayer', false),
('Цитрамон', 'Парацетамол, кофеин, ацетилсалициловая кислота', 'Таблетки', 'стандарт', 'Фармстандарт', false),
('Но-шпа', 'Дротаверин', 'Таблетки', '40 мг', 'Sanofi', false),
('Смекта', 'Смектит диоктаэдрический', 'Порошок', '3 г', 'Ipsen', false),
('Лоперамид', 'Лоперамид', 'Капсулы', '2 мг', 'Teva', false),
('Фенистил', 'Диметинден', 'Капли', '1 мг/мл', 'Novartis', false),
('Називин', 'Оксиметазолин', 'Спрей', '0,05%', 'Bayer', false),
('Валерьянка', 'Экстракт валерианы', 'Таблетки', '20 мг', 'Фармстандарт', false),
('Мезим', 'Панкреатин', 'Таблетки', '10000 ЕД', 'Berlin-Chemie', false);

--changeset cursor:006-seed-stock-for-new-drugs
INSERT INTO stock_items(pharmacy_id, drug_id, price, quantity) VALUES
(1, 3, 4.50, 100), (1, 4, 12.00, 80), (1, 5, 8.90, 60), (1, 6, 6.20, 90), (1, 7, 15.50, 40),
(1, 8, 9.30, 70), (1, 9, 11.00, 50), (1, 10, 3.20, 120), (1, 11, 18.00, 30), (1, 12, 5.50, 95),
(2, 3, 4.20, 90), (2, 4, 11.50, 70), (2, 5, 9.10, 55), (2, 6, 6.50, 85), (2, 7, 16.00, 35),
(2, 8, 9.00, 65), (2, 9, 10.50, 45), (2, 10, 3.50, 110), (2, 11, 17.50, 25), (2, 12, 5.20, 90);

--changeset cursor:007-seed-10-users
-- Password for all: password (BCrypt hash)
INSERT INTO users(email, password_hash, full_name) VALUES
('user1@mail.com', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Иван Петров'),
('user2@mail.com', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Мария Сидорова'),
('user3@mail.com', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Алексей Козлов'),
('user4@mail.com', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Елена Новикова'),
('user5@mail.com', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Дмитрий Морозов'),
('user6@mail.com', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Анна Волкова'),
('user7@mail.com', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Сергей Соколов'),
('user8@mail.com', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Ольга Лебедева'),
('user9@mail.com', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Николай Кузнецов'),
('user10@mail.com', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Татьяна Попова');

--changeset cursor:008-seed-user-roles
INSERT INTO user_roles(user_id, role_id) 
SELECT u.id, r.id FROM users u CROSS JOIN roles r 
WHERE r.name = 'USER' AND u.email ~ '^user[0-9]+@mail\.com$'
ON CONFLICT (user_id, role_id) DO NOTHING;

--changeset cursor:009-seed-pharmacy-users
-- pharmacy1@apteka.by -> Аптека 1, pharmacy2@apteka.by -> Аптека 2
INSERT INTO users(email, password_hash, full_name) VALUES
('pharmacy1@apteka.by', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Фармацевт Аптека 1'),
('pharmacy2@apteka.by', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Фармацевт Аптека 2');

INSERT INTO user_roles(user_id, role_id) SELECT u.id, r.id FROM users u CROSS JOIN roles r WHERE u.email = 'pharmacy1@apteka.by' AND r.name = 'PHARMACY';
INSERT INTO user_roles(user_id, role_id) SELECT u.id, r.id FROM users u CROSS JOIN roles r WHERE u.email = 'pharmacy2@apteka.by' AND r.name = 'PHARMACY';

INSERT INTO pharmacy_users(user_id, pharmacy_id) SELECT u.id, 1 FROM users u WHERE u.email = 'pharmacy1@apteka.by';
INSERT INTO pharmacy_users(user_id, pharmacy_id) SELECT u.id, 2 FROM users u WHERE u.email = 'pharmacy2@apteka.by';

--changeset cursor:010-seed-admin
INSERT INTO users(email, password_hash, full_name) VALUES
('admin@apteka.by', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Администратор');
INSERT INTO user_roles(user_id, role_id) SELECT u.id, r.id FROM users u CROSS JOIN roles r WHERE u.email = 'admin@apteka.by' AND r.name = 'ADMIN';
