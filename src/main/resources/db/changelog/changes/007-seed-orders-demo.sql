--liquibase formatted sql

--changeset cursor:015-seed-demo-orders
-- Демонстрационные заказы для user1@mail.com и user2@mail.com (пароль: password)

INSERT INTO orders (user_id, pharmacy_id, status, order_number, phone, delivery_type, delivery_address)
SELECT u.id, 1, 'COMPLETED', 'ORD-SEED-00001', '+375291112233', 'PICKUP', NULL
FROM users u WHERE u.email = 'user1@mail.com';

INSERT INTO order_items (order_id, stock_item_id, quantity, item_price)
SELECT o.id, si.id, 2, si.price
FROM orders o
CROSS JOIN LATERAL (SELECT id, price FROM stock_items WHERE pharmacy_id = 1 ORDER BY id LIMIT 1) si
WHERE o.order_number = 'ORD-SEED-00001';

INSERT INTO orders (user_id, pharmacy_id, status, order_number, phone, delivery_type, delivery_address)
SELECT u.id, 2, 'CONFIRMED', 'ORD-SEED-00002', '+375291112234', 'DELIVERY', 'Минск, ул. Примерная, 5'
FROM users u WHERE u.email = 'user1@mail.com';

INSERT INTO order_items (order_id, stock_item_id, quantity, item_price)
SELECT o.id, si.id, 1, si.price
FROM orders o
CROSS JOIN LATERAL (SELECT id, price FROM stock_items WHERE pharmacy_id = 2 ORDER BY id LIMIT 1) si
WHERE o.order_number = 'ORD-SEED-00002';

INSERT INTO orders (user_id, pharmacy_id, status, order_number, phone, delivery_type, delivery_address)
SELECT u.id, 1, 'CREATED', 'ORD-SEED-00003', '+375291112235', 'PICKUP', NULL
FROM users u WHERE u.email = 'user2@mail.com';

INSERT INTO order_items (order_id, stock_item_id, quantity, item_price)
SELECT o.id, si.id, 1, si.price
FROM orders o
CROSS JOIN LATERAL (SELECT id, price FROM stock_items WHERE pharmacy_id = 1 ORDER BY id OFFSET 1 LIMIT 1) si
WHERE o.order_number = 'ORD-SEED-00003';

INSERT INTO orders (user_id, pharmacy_id, status, order_number, phone, delivery_type, delivery_address)
SELECT u.id, 2, 'CANCELLED', 'ORD-SEED-00004', '+375291112236', 'PICKUP', NULL
FROM users u WHERE u.email = 'user2@mail.com';

INSERT INTO order_items (order_id, stock_item_id, quantity, item_price)
SELECT o.id, si.id, 3, si.price
FROM orders o
CROSS JOIN LATERAL (SELECT id, price FROM stock_items WHERE pharmacy_id = 2 ORDER BY id OFFSET 2 LIMIT 1) si
WHERE o.order_number = 'ORD-SEED-00004';
