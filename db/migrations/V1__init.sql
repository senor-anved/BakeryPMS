-- V1__init.sql
-- Схема учёта пекарни: сырьё, изделия, техкарты и состав техкарт.
--
-- Правила:
--   * остатки — BIGINT в базовой единице (мг, мл, шт), как в модели;
--   * названия уникальны: этому соответствуют DuplicateNameException в коде;
--   * у изделия не больше одной техкарты: UNIQUE(product_id) — связь 1:1;
--   * stock >= 0 повторяет инвариант StockItem: остаток не бывает отрицательным.

CREATE TABLE ingredients (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name      VARCHAR(120) NOT NULL UNIQUE,
    unit_type VARCHAR(10)  NOT NULL CHECK (unit_type IN ('MASS', 'VOLUME', 'PIECE')),
    stock     BIGINT       NOT NULL DEFAULT 0 CHECK (stock >= 0)
);

CREATE TABLE products (
    id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name  VARCHAR(120) NOT NULL UNIQUE,
    stock BIGINT       NOT NULL DEFAULT 0 CHECK (stock >= 0)
);

CREATE TABLE tech_cards (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id BIGINT NOT NULL UNIQUE REFERENCES products (id) ON DELETE CASCADE
);

CREATE TABLE tech_card_items (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tech_card_id  BIGINT NOT NULL REFERENCES tech_cards (id) ON DELETE CASCADE,
    ingredient_id BIGINT NOT NULL REFERENCES ingredients (id) ON DELETE RESTRICT,
    quantity      BIGINT NOT NULL CHECK (quantity > 0),
    CONSTRAINT tech_card_items_unique UNIQUE (tech_card_id, ingredient_id)
);

CREATE INDEX tech_card_items_ingredient_idx ON tech_card_items (ingredient_id);
