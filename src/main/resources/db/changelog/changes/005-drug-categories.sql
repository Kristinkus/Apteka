--liquibase formatted sql

--changeset cursor:014-drug-categories
CREATE TABLE drug_categories (id BIGSERIAL PRIMARY KEY, name VARCHAR(100) UNIQUE NOT NULL);
CREATE TABLE drug_category (drug_id BIGINT NOT NULL, category_id BIGINT NOT NULL, PRIMARY KEY (drug_id, category_id));
ALTER TABLE drug_category ADD CONSTRAINT fk_drug_category_drug FOREIGN KEY (drug_id) REFERENCES drugs(id) ON DELETE CASCADE;
ALTER TABLE drug_category ADD CONSTRAINT fk_drug_category_category FOREIGN KEY (category_id) REFERENCES drug_categories(id) ON DELETE CASCADE;

ALTER TABLE drugs ADD COLUMN description TEXT;

INSERT INTO drug_categories(name) VALUES ('Жаропонижающее'), ('Обезболивающее'), ('Насморк'), ('Кашель'), ('Желудок'), ('Успокоительное'), ('Пищеварение'), ('Аллергия');

--changeset cursor:015-drug-category-mapping
INSERT INTO drug_category(drug_id, category_id)
SELECT d.id, c.id FROM drugs d CROSS JOIN drug_categories c
WHERE (d.trade_name = 'Нурофен' AND c.name IN ('Жаропонижающее', 'Обезболивающее'))
   OR (d.trade_name = 'Парацетамол' AND c.name IN ('Жаропонижающее', 'Обезболивающее'))
   OR (d.trade_name = 'Аспирин' AND c.name IN ('Жаропонижающее', 'Обезболивающее'))
   OR (d.trade_name = 'Цитрамон' AND c.name = 'Обезболивающее')
   OR (d.trade_name = 'Но-шпа' AND c.name = 'Обезболивающее')
   OR (d.trade_name = 'Називин' AND c.name = 'Насморк')
   OR (d.trade_name = 'Смекта' AND c.name IN ('Желудок', 'Пищеварение'))
   OR (d.trade_name = 'Лоперамид' AND c.name = 'Желудок')
   OR (d.trade_name = 'Фенистил' AND c.name = 'Аллергия')
   OR (d.trade_name = 'Валерьянка' AND c.name = 'Успокоительное')
   OR (d.trade_name = 'Мезим' AND c.name = 'Пищеварение')
   OR (d.trade_name = 'Амоксиклав' AND c.name = 'Жаропонижающее');

--changeset cursor:016-drug-categories-timestamps
ALTER TABLE drug_categories ADD COLUMN created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE drug_categories ADD COLUMN updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP;
