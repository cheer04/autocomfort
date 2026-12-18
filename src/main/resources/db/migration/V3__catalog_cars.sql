-- =====================================================================
-- V3. Этап 2 «Каталог»: штрихкод товара, справочник автомобилей,
-- совместимость товара с поколениями (UC-03, UC-04, UC-05).
-- V1 не правится: новые колонки и таблицы добавляет новая миграция.
-- =====================================================================

-- Штрихкод необязателен, но уникален, если указан (П8).
-- UNIQUE в PostgreSQL допускает сколько угодно NULL.
ALTER TABLE product ADD COLUMN barcode VARCHAR(50);
ALTER TABLE product ADD CONSTRAINT product_barcode_key UNIQUE (barcode);

CREATE TABLE car_make (
    id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE car_model (
    id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    make_id BIGINT       NOT NULL REFERENCES car_make (id),
    name    VARCHAR(100) NOT NULL,
    CONSTRAINT car_model_make_name_key UNIQUE (make_id, name)
);

CREATE TABLE car_generation (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    model_id  BIGINT       NOT NULL REFERENCES car_model (id),
    name      VARCHAR(100) NOT NULL,
    year_from INTEGER      NOT NULL,
    year_to   INTEGER,                                  -- NULL: выпускается сейчас
    CONSTRAINT car_generation_model_name_key UNIQUE (model_id, name),
    CONSTRAINT car_generation_years_check CHECK (year_to IS NULL OR year_to >= year_from)
);

-- Многие ко многим: товар подходит к нескольким поколениям и наоборот.
CREATE TABLE product_compatibility (
    product_id        BIGINT NOT NULL REFERENCES product (id),
    car_generation_id BIGINT NOT NULL REFERENCES car_generation (id),
    PRIMARY KEY (product_id, car_generation_id)
);

-- Подбор «товары для поколения» ищет по второму столбцу ключа.
CREATE INDEX product_compatibility_generation_idx
    ON product_compatibility (car_generation_id);
