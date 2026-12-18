-- =====================================================================
-- V5. Этап 3 «Продажи»: смена, продажа (чек), возврат от покупателя.
-- Журнал движений получает ссылки на продажу и возврат (ADR-011).
-- =====================================================================

-- ---------------------------------------------------------------------
-- Смена продавца (UC-08, UC-11)
-- ---------------------------------------------------------------------
CREATE TABLE shift (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    seller_id BIGINT      NOT NULL REFERENCES app_user (id),
    opened_at TIMESTAMP   NOT NULL DEFAULT LOCALTIMESTAMP,
    closed_at TIMESTAMP,
    status    VARCHAR(10) NOT NULL DEFAULT 'OPEN',
    CONSTRAINT shift_status_check CHECK (status IN ('OPEN', 'CLOSED')),
    CONSTRAINT shift_status_matches_check CHECK (
        (status = 'OPEN'   AND closed_at IS NULL)
     OR (status = 'CLOSED' AND closed_at IS NOT NULL AND closed_at >= opened_at)
    )
);

-- П6: у продавца не больше одной открытой смены. Частичный индекс
-- проверяет уникальность только среди строк со status = 'OPEN'.
CREATE UNIQUE INDEX shift_one_open_per_seller_idx
    ON shift (seller_id) WHERE status = 'OPEN';

-- ---------------------------------------------------------------------
-- Продажа (чек), UC-09
-- ---------------------------------------------------------------------
CREATE SEQUENCE sale_number_seq;

CREATE TABLE sale (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    number    VARCHAR(20) NOT NULL UNIQUE
              DEFAULT ('Ч-' || nextval('sale_number_seq')),
    posted_at TIMESTAMP   NOT NULL DEFAULT LOCALTIMESTAMP,
    shift_id  BIGINT      NOT NULL REFERENCES shift (id)
);

CREATE INDEX sale_shift_idx     ON sale (shift_id);
CREATE INDEX sale_posted_at_idx ON sale (posted_at);

CREATE TABLE sale_item (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sale_id    BIGINT         NOT NULL REFERENCES sale (id),
    product_id BIGINT         NOT NULL REFERENCES product (id),
    quantity   NUMERIC(12, 3) NOT NULL,
    price      NUMERIC(12, 2) NOT NULL,                 -- снимок цены (П9, ADR-005)
    CONSTRAINT sale_item_product_key UNIQUE (sale_id, product_id),
    CONSTRAINT sale_item_quantity_check CHECK (quantity > 0),   -- П10
    CONSTRAINT sale_item_price_check    CHECK (price > 0)
);

-- ---------------------------------------------------------------------
-- Возврат от покупателя, UC-10
-- ---------------------------------------------------------------------
CREATE SEQUENCE customer_return_number_seq;

CREATE TABLE customer_return (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    number    VARCHAR(20)  NOT NULL UNIQUE
              DEFAULT ('В-' || nextval('customer_return_number_seq')),
    posted_at TIMESTAMP    NOT NULL DEFAULT LOCALTIMESTAMP,
    shift_id  BIGINT       NOT NULL REFERENCES shift (id),
    sale_id   BIGINT       NOT NULL REFERENCES sale (id),
    reason    VARCHAR(500) NOT NULL,
    CONSTRAINT customer_return_reason_check CHECK (length(trim(reason)) > 0)
);

CREATE INDEX customer_return_sale_idx  ON customer_return (sale_id);
CREATE INDEX customer_return_shift_idx ON customer_return (shift_id);

CREATE TABLE customer_return_item (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_return_id BIGINT         NOT NULL REFERENCES customer_return (id),
    product_id         BIGINT         NOT NULL REFERENCES product (id),
    quantity           NUMERIC(12, 3) NOT NULL,
    CONSTRAINT customer_return_item_product_key UNIQUE (customer_return_id, product_id),
    CONSTRAINT customer_return_item_quantity_check CHECK (quantity > 0)   -- П10
);

-- ---------------------------------------------------------------------
-- Журнал движений: ещё два вида документа-основания (ADR-011)
-- ---------------------------------------------------------------------
ALTER TABLE stock_movement ADD COLUMN sale_id            BIGINT REFERENCES sale (id);
ALTER TABLE stock_movement ADD COLUMN customer_return_id BIGINT REFERENCES customer_return (id);

ALTER TABLE stock_movement DROP CONSTRAINT stock_movement_type_check;
ALTER TABLE stock_movement DROP CONSTRAINT stock_movement_one_document_check;
ALTER TABLE stock_movement DROP CONSTRAINT stock_movement_type_matches_check;

ALTER TABLE stock_movement ADD CONSTRAINT stock_movement_type_check
    CHECK (type IN ('RECEIPT', 'WRITE_OFF', 'SALE', 'CUSTOMER_RETURN'));

ALTER TABLE stock_movement ADD CONSTRAINT stock_movement_one_document_check
    CHECK (num_nonnulls(receipt_id, write_off_id, sale_id, customer_return_id) = 1);

ALTER TABLE stock_movement ADD CONSTRAINT stock_movement_type_matches_check
    CHECK (
        (type = 'RECEIPT'         AND receipt_id         IS NOT NULL AND quantity_change > 0)
     OR (type = 'CUSTOMER_RETURN' AND customer_return_id IS NOT NULL AND quantity_change > 0)
     OR (type = 'WRITE_OFF'       AND write_off_id       IS NOT NULL AND quantity_change < 0)
     OR (type = 'SALE'            AND sale_id            IS NOT NULL AND quantity_change < 0)
    );
