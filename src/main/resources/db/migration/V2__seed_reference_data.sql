-- =====================================================================
-- V3. Seed-данные: пользователи, справочники, поставщики, товары
-- (блок 2.1: экранов администратора в v1 нет, всё заводит seed).
--
-- Остатков, приёмок и движений здесь НЕТ: остаток появляется только
-- через проведённый документ, иначе нарушится П2 (остаток = сумма движений).
-- =====================================================================


-- Пользователи. Пароли для разработки совпадают с логинами:
-- storekeeper / storekeeper, seller / seller, manager / manager.
-- Хеши BCrypt (cost 10), их проверит Spring Security на этапе 4.
INSERT INTO app_user (login, password_hash, full_name, role) VALUES
    ('storekeeper', '$2a$10$1UnMVoAJzkQLE81vC4HsGehdwOHQMqv5bC3R4jweqfv0X2vh5mvZ2', 'Иванова Анна Сергеевна',   'STOREKEEPER'),
    ('seller',      '$2a$10$5vJEX//XkCs5vpaDQhQ6tOnyKjtiZfEiAuttoJjpCK9F.wvmjG3DK', 'Петров Олег Николаевич',   'SELLER'),
    ('manager',     '$2a$10$DsQgRt.oD29nBgEm7BqRNOef7uFxWJ/FnV58OHulmkfIzEeL6dKoe', 'Смирнова Елена Павловна',  'MANAGER');


INSERT INTO category (name) VALUES
    ('Фильтры'),
    ('Свечи зажигания'),
    ('Масла и жидкости'),
    ('Щётки стеклоочистителя'),
    ('Аксессуары салона');

INSERT INTO brand (name) VALUES
    ('Bosch'),
    ('Mann-Filter'),
    ('NGK'),
    ('Castrol'),
    ('Autoprofi');

INSERT INTO unit (code, name) VALUES
    ('шт',   'штука'),
    ('компл', 'комплект'),
    ('л',    'литр');


INSERT INTO supplier (name, requisites) VALUES
    ('ООО «Автодеталь»',   'ИНН 7701000001, г. Москва'),
    ('ООО «Мотор-Снаб»',   'ИНН 7701000002, г. Москва'),
    ('ИП Соколов А. В.',   NULL);


-- Товары ссылаются на справочники по названию/коду, а не по числовому id:
-- так seed не зависит от того, какие id выдала база.
INSERT INTO product (article, name, category_id, brand_id, unit_id, retail_price)
SELECT p.article, p.name, c.id, b.id, u.id, p.retail_price
FROM (VALUES
    ('W712/75',   'Фильтр масляный W712/75',              'Фильтры',                'Mann-Filter', 'шт',    650.00),
    ('C27009',    'Фильтр воздушный C27009',              'Фильтры',                'Mann-Filter', 'шт',    980.00),
    ('BKR6E',     'Свеча зажигания BKR6E',                'Свечи зажигания',        'NGK',         'шт',    420.00),
    ('BKR6E-SET', 'Комплект свечей BKR6E (4 шт.)',        'Свечи зажигания',        'NGK',         'компл', 1590.00),
    ('EDGE-5W30', 'Масло моторное Castrol EDGE 5W-30',    'Масла и жидкости',       'Castrol',     'л',     1150.00),
    ('AR600S',    'Щётка стеклоочистителя Aerotwin 600',  'Щётки стеклоочистителя', 'Bosch',       'шт',    1890.00),
    ('AP-MAT-01', 'Коврики салона резиновые',             'Аксессуары салона',      'Autoprofi',   'компл', 2490.00)
) AS p (article, name, category_name, brand_name, unit_code, retail_price)
JOIN category c ON c.name = p.category_name
JOIN brand    b ON b.name = p.brand_name
JOIN unit     u ON u.code = p.unit_code;
