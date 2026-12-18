-- =====================================================================
-- V4. Seed этапа 2: марки, модели, поколения, совместимость
-- seed-товаров и штрихкоды. Ссылки — по названиям, а не по id.
-- =====================================================================

INSERT INTO car_make (name) VALUES ('Toyota'), ('Lada'), ('Volkswagen');

INSERT INTO car_model (make_id, name)
SELECT m.id, x.model
FROM (VALUES ('Toyota', 'Camry'), ('Toyota', 'Corolla'),
             ('Lada', 'Vesta'), ('Lada', 'Granta'),
             ('Volkswagen', 'Polo')) AS x (make, model)
JOIN car_make m ON m.name = x.make;

INSERT INTO car_generation (model_id, name, year_from, year_to)
SELECT md.id, x.gen, x.y_from, x.y_to
FROM (VALUES ('Camry',   'XV50', 2011, 2017),
             ('Camry',   'XV70', 2017, NULL),
             ('Corolla', 'E210', 2018, NULL),
             ('Vesta',   '1-е поколение', 2015, NULL),
             ('Granta',  '1-е поколение', 2011, NULL),
             ('Polo',    'Mk5 седан', 2010, 2020)) AS x (model, gen, y_from, y_to)
JOIN car_model md ON md.name = x.model;

INSERT INTO product_compatibility (product_id, car_generation_id)
SELECT p.id, g.id
FROM (VALUES ('W712/75',   'Polo',    'Mk5 седан'),
             ('W712/75',   'Vesta',   '1-е поколение'),
             ('C27009',    'Camry',   'XV70'),
             ('BKR6E',     'Granta',  '1-е поколение'),
             ('BKR6E',     'Vesta',   '1-е поколение'),
             ('BKR6E-SET', 'Granta',  '1-е поколение'),
             ('EDGE-5W30', 'Camry',   'XV50'),
             ('EDGE-5W30', 'Camry',   'XV70'),
             ('EDGE-5W30', 'Corolla', 'E210'),
             ('AR600S',    'Camry',   'XV70'),
             ('AP-MAT-01', 'Polo',    'Mk5 седан')) AS x (article, model, gen)
JOIN product p        ON p.article = x.article
JOIN car_model md     ON md.name = x.model
JOIN car_generation g ON g.model_id = md.id AND g.name = x.gen;

UPDATE product SET barcode = '4011558733126' WHERE article = 'W712/75';
UPDATE product SET barcode = '0087295110232' WHERE article = 'BKR6E';
UPDATE product SET barcode = '4008177071140' WHERE article = 'EDGE-5W30';
