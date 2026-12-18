-- =====================================================================
-- V2. Схема этапа 1 «Ядро склада»
-- Пользователи, справочники каталога, товар, поставщик,
-- приёмка, списание, журнал движений, текущий остаток.
-- Штрихкод, справочник автомобилей и совместимость добавит этап 2,
-- смены, продажи и возвраты (и их ссылки в stock_movement) добавит этап 3.
-- =====================================================================


-- ---------------------------------------------------------------------
-- Модуль users
-- ---------------------------------------------------------------------

-- "user" в PostgreSQL зарезервированное слово, поэтому app_user.
CREATE TABLE app_user (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    login         VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,              -- BCrypt-хеш, сам пароль не храним (НФТ 3)
    full_name     VARCHAR(200) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    CONSTRAINT app_user_role_check
        CHECK (role IN ('STOREKEEPER', 'SELLER', 'MANAGER'))   -- enum Role (ADR-002)
);


-- ---------------------------------------------------------------------
-- Модуль catalog: справочники и товар
-- ---------------------------------------------------------------------

CREATE TABLE category (
    id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE brand (
    id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE unit (
    id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code VARCHAR(10)  NOT NULL UNIQUE,                -- шт, компл, л
    name VARCHAR(50)  NOT NULL
);

CREATE TABLE product (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    article      VARCHAR(50)   NOT NULL UNIQUE,       -- П8: артикул обязателен и уникален
    name         VARCHAR(200)  NOT NULL,
    category_id  BIGINT        NOT NULL REFERENCES category (id),
    brand_id     BIGINT        NOT NULL REFERENCES brand (id),
    unit_id      BIGINT        NOT NULL REFERENCES unit (id),
    retail_price NUMERIC(12, 2) NOT NULL,
    CONSTRAINT product_retail_price_check CHECK (retail_price > 0)   -- UC-05: цена > 0
);


-- ---------------------------------------------------------------------
-- Модуль stock: поставщик
-- ---------------------------------------------------------------------

CREATE TABLE supplier (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(200) NOT NULL UNIQUE,
    requisites TEXT                                   -- ИНН, адрес и т. п.; необязательно
);


-- ---------------------------------------------------------------------
-- Модуль stock: приёмка (UC-07)
-- ---------------------------------------------------------------------

-- Своя последовательность для номеров приёмок: номера не зависят
-- от числа одновременно работающих пользователей (блок 3).
CREATE SEQUENCE receipt_number_seq;

CREATE TABLE receipt (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    number      VARCHAR(20) NOT NULL UNIQUE
                DEFAULT ('П-' || nextval('receipt_number_seq')),
    posted_at   TIMESTAMP   NOT NULL DEFAULT LOCALTIMESTAMP,
    supplier_id BIGINT      NOT NULL REFERENCES supplier (id),
    posted_by   BIGINT      NOT NULL REFERENCES app_user (id)
);

CREATE TABLE receipt_item (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    receipt_id     BIGINT         NOT NULL REFERENCES receipt (id),
    product_id     BIGINT         NOT NULL REFERENCES product (id),
    quantity       NUMERIC(12, 3) NOT NULL,
    purchase_price NUMERIC(12, 2) NOT NULL,
    CONSTRAINT receipt_item_quantity_check       CHECK (quantity > 0),        -- П10
    CONSTRAINT receipt_item_purchase_price_check CHECK (purchase_price >= 0)  -- UC-07
);


-- ---------------------------------------------------------------------
-- Модуль stock: списание (UC-12)
-- ---------------------------------------------------------------------

CREATE SEQUENCE write_off_number_seq;

CREATE TABLE write_off (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    number    VARCHAR(20) NOT NULL UNIQUE
              DEFAULT ('С-' || nextval('write_off_number_seq')),
    posted_at TIMESTAMP   NOT NULL DEFAULT LOCALTIMESTAMP,
    reason    VARCHAR(20) NOT NULL,
    posted_by BIGINT      NOT NULL REFERENCES app_user (id),
    CONSTRAINT write_off_reason_check
        CHECK (reason IN ('DEFECT', 'SPOILAGE', 'LOSS', 'OWN_NEEDS', 'ACCOUNTING_ERROR'))
);

CREATE TABLE write_off_item (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    write_off_id BIGINT         NOT NULL REFERENCES write_off (id),
    product_id   BIGINT         NOT NULL REFERENCES product (id),
    quantity     NUMERIC(12, 3) NOT NULL,
    CONSTRAINT write_off_item_quantity_check CHECK (quantity > 0)             -- П10
);


-- ---------------------------------------------------------------------
-- Модуль stock: журнал движений и текущий остаток (ADR-009, ADR-011)
-- ---------------------------------------------------------------------

-- Журнал: записи только добавляются, это источник истины (ADR-009).
CREATE TABLE stock_movement (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id      BIGINT         NOT NULL REFERENCES product (id),
    quantity_change NUMERIC(12, 3) NOT NULL,          -- со знаком: + приход, − расход
    type            VARCHAR(20)    NOT NULL,
    created_at      TIMESTAMP      NOT NULL DEFAULT LOCALTIMESTAMP,
    created_by      BIGINT         NOT NULL REFERENCES app_user (id),

    -- Документ-основание (ADR-011). sale_id и customer_return_id
    -- добавит миграция этапа 3 вместе с таблицами sale и customer_return.
    receipt_id      BIGINT REFERENCES receipt (id),
    write_off_id    BIGINT REFERENCES write_off (id),

    CONSTRAINT stock_movement_type_check
        CHECK (type IN ('RECEIPT', 'WRITE_OFF')),

    -- Ровно одна ссылка на документ заполнена (ADR-011).
    CONSTRAINT stock_movement_one_document_check
        CHECK (num_nonnulls(receipt_id, write_off_id) = 1),

    -- Тип, ссылка и знак согласованы между собой:
    -- приход ссылается на приёмку и положителен, списание — на списание и отрицательно.
    CONSTRAINT stock_movement_type_matches_check
        CHECK (
            (type = 'RECEIPT'   AND receipt_id   IS NOT NULL AND quantity_change > 0)
         OR (type = 'WRITE_OFF' AND write_off_id IS NOT NULL AND quantity_change < 0)
        )
);

-- Движения товара (UC-13) и остаток на дату (UC-14) ищут по товару и дате.
CREATE INDEX stock_movement_product_created_idx
    ON stock_movement (product_id, created_at);

-- Текущий остаток: одна строка на товар (ADR-003: без мест хранения).
-- Строка появляется при первой приёмке товара (INSERT … ON CONFLICT, UC-07).
CREATE TABLE stock_balance (
    product_id BIGINT         PRIMARY KEY REFERENCES product (id),
    quantity   NUMERIC(12, 3) NOT NULL,
    CONSTRAINT stock_balance_quantity_check CHECK (quantity >= 0)            -- П1, вторая линия обороны
);
