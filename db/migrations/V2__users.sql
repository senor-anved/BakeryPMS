-- V2__users.sql
-- Пользователи веб-интерфейса. Пароль хранится только в виде хеша PBKDF2:
-- plaintext в базе не появляется никогда.

CREATE TABLE users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username      VARCHAR(60)  NOT NULL UNIQUE,
    password_hash VARCHAR(200) NOT NULL,
    role          VARCHAR(20)  NOT NULL
        CHECK (role IN ('BAKER', 'STOREKEEPER', 'MANAGER', 'ADMIN')),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
