-- BankCore Normalized MySQL 8 Schema

CREATE TABLE users (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    email         VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE customers (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL UNIQUE,
    full_name  VARCHAR(120) NOT NULL,
    phone      VARCHAR(20)  NOT NULL,
    address    VARCHAR(255),
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_customers_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE accounts (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id    BIGINT         NOT NULL,
    account_number VARCHAR(20)    NOT NULL UNIQUE,
    account_type   VARCHAR(20)    NOT NULL DEFAULT 'SAVINGS',
    balance        DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    status         VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    version        BIGINT         NOT NULL DEFAULT 0,
    created_at     TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_accounts_customer FOREIGN KEY (customer_id) REFERENCES customers (id) ON DELETE CASCADE,
    CONSTRAINT chk_accounts_balance_non_negative CHECK (balance >= 0)
);

CREATE TABLE transactions (
    id                          BIGINT AUTO_INCREMENT PRIMARY KEY,
    reference_id                VARCHAR(40)    NOT NULL UNIQUE,
    account_id                  BIGINT         NOT NULL,
    counterparty_account_number VARCHAR(20),
    transaction_type            VARCHAR(20)    NOT NULL,
    amount                      DECIMAL(15, 2) NOT NULL,
    balance_after               DECIMAL(15, 2) NOT NULL,
    status                      VARCHAR(20)    NOT NULL DEFAULT 'SUCCESS',
    description                 VARCHAR(255),
    created_at                  TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_transactions_account FOREIGN KEY (account_id) REFERENCES accounts (id) ON DELETE CASCADE,
    CONSTRAINT chk_transactions_amount_positive CHECK (amount > 0)
);

CREATE TABLE beneficiaries (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id    BIGINT       NOT NULL,
    nickname       VARCHAR(100) NOT NULL,
    account_number VARCHAR(20)  NOT NULL,
    bank_name      VARCHAR(100) NOT NULL DEFAULT 'BankCore',
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_beneficiaries_customer FOREIGN KEY (customer_id) REFERENCES customers (id) ON DELETE CASCADE,
    CONSTRAINT uq_beneficiary_customer_account UNIQUE (customer_id, account_number)
);

CREATE TABLE audit_logs (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT,
    action      VARCHAR(80)  NOT NULL,
    entity_type VARCHAR(50)  NOT NULL,
    entity_id   VARCHAR(50),
    details     VARCHAR(500),
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_logs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX idx_accounts_customer ON accounts (customer_id);
CREATE INDEX idx_accounts_number ON accounts (account_number);
CREATE INDEX idx_transactions_account_date ON transactions (account_id, created_at);
CREATE INDEX idx_transactions_type ON transactions (transaction_type);
CREATE INDEX idx_beneficiaries_customer ON beneficiaries (customer_id);
CREATE INDEX idx_audit_logs_user_date ON audit_logs (user_id, created_at);
