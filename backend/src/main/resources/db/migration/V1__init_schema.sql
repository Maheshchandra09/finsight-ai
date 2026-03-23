-- V1__init_schema.sql
-- FinSight AI - Initial Database Schema

CREATE TABLE users (
    id          BIGSERIAL PRIMARY KEY,
    email       VARCHAR(255) NOT NULL UNIQUE,
    name        VARCHAR(255) NOT NULL,
    currency    VARCHAR(3)   NOT NULL DEFAULT 'INR',
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    icon        VARCHAR(50),
    color       VARCHAR(7),
    is_system   BOOLEAN      NOT NULL DEFAULT FALSE   -- system vs user-defined
);

-- Seed system categories (AI will map to these)
INSERT INTO categories (name, icon, color, is_system) VALUES
    ('Food & Dining',     'utensils',     '#FF6B6B', TRUE),
    ('Transportation',    'car',          '#4ECDC4', TRUE),
    ('Shopping',          'shopping-bag', '#45B7D1', TRUE),
    ('Entertainment',     'film',         '#96CEB4', TRUE),
    ('Healthcare',        'heart',        '#FFEAA7', TRUE),
    ('Utilities',         'zap',          '#DDA0DD', TRUE),
    ('Housing',           'home',         '#98D8C8', TRUE),
    ('Education',         'book',         '#F7DC6F', TRUE),
    ('Travel',            'plane',        '#BB8FCE', TRUE),
    ('Subscriptions',     'repeat',       '#85C1E9', TRUE),
    ('Income',            'trending-up',  '#82E0AA', TRUE),
    ('Other',             'more-horizontal', '#BDC3C7', TRUE);

CREATE TABLE expenses (
    id               BIGSERIAL PRIMARY KEY,
    user_id          BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category_id      BIGINT       REFERENCES categories(id),
    amount           DECIMAL(12,2) NOT NULL,
    currency         VARCHAR(3)   NOT NULL DEFAULT 'INR',
    description      TEXT         NOT NULL,
    merchant         VARCHAR(255),
    transaction_date DATE         NOT NULL,
    source           VARCHAR(50)  NOT NULL DEFAULT 'MANUAL',  -- MANUAL | CSV_IMPORT | API
    ai_categorized   BOOLEAN      NOT NULL DEFAULT FALSE,     -- was category set by AI?
    ai_confidence    DECIMAL(4,3),                            -- 0.000 - 1.000
    embedding_id     VARCHAR(255),                            -- ref to vector store entry
    tags             TEXT[],                                  -- flexible tagging
    notes            TEXT,
    created_at       TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_expenses_user_id     ON expenses(user_id);
CREATE INDEX idx_expenses_date        ON expenses(transaction_date);
CREATE INDEX idx_expenses_category    ON expenses(category_id);
CREATE INDEX idx_expenses_user_date   ON expenses(user_id, transaction_date DESC);

CREATE TABLE budgets (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category_id  BIGINT       REFERENCES categories(id),
    amount       DECIMAL(12,2) NOT NULL,
    period       VARCHAR(20)  NOT NULL DEFAULT 'MONTHLY',   -- MONTHLY | WEEKLY | YEARLY
    month        INTEGER,    -- 1-12 for monthly budgets
    year         INTEGER,
    created_at   TIMESTAMP   NOT NULL DEFAULT NOW()
);

CREATE TABLE ai_query_log (
    id             BIGSERIAL PRIMARY KEY,
    user_id        BIGINT   NOT NULL REFERENCES users(id),
    query          TEXT     NOT NULL,
    response       TEXT     NOT NULL,
    tokens_used    INTEGER,
    latency_ms     INTEGER,
    created_at     TIMESTAMP NOT NULL DEFAULT NOW()
);
