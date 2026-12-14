CREATE TABLE member (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE account (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    owner_member_id BIGINT REFERENCES member (id),
    type VARCHAR(24) NOT NULL CHECK (type IN ('PERSONAL', 'PASS_THROUGH', 'MERCHANT_PAYABLE')),
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'SUSPENDED', 'CLOSED')),
    balance BIGINT NOT NULL DEFAULT 0 CHECK (balance >= 0),
    CHECK ((type = 'PERSONAL') = (owner_member_id IS NOT NULL)),
    UNIQUE (id, owner_member_id)
);

CREATE TABLE couple (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pass_through_account_id BIGINT NOT NULL UNIQUE REFERENCES account (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE couple_member (
    couple_id BIGINT NOT NULL REFERENCES couple (id),
    member_id BIGINT NOT NULL REFERENCES member (id),
    linked_account_id BIGINT NOT NULL,
    split_ratio SMALLINT NOT NULL CHECK (split_ratio BETWEEN 0 AND 100),
    consented_at TIMESTAMPTZ,
    left_at TIMESTAMPTZ,
    PRIMARY KEY (couple_id, member_id),
    FOREIGN KEY (linked_account_id, member_id) REFERENCES account (id, owner_member_id)
);

CREATE UNIQUE INDEX couple_member_one_active_couple_idx
    ON couple_member (member_id) WHERE left_at IS NULL;

CREATE TABLE card (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    couple_id BIGINT NOT NULL,
    holder_member_id BIGINT NOT NULL,
    last_four VARCHAR(4) NOT NULL CHECK (last_four ~ '^[0-9]{4}$'),
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'SUSPENDED', 'CLOSED')),
    FOREIGN KEY (couple_id, holder_member_id) REFERENCES couple_member (couple_id, member_id)
);

CREATE TABLE payment_authorization (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    card_id BIGINT NOT NULL REFERENCES card (id),
    idempotency_key VARCHAR(128) NOT NULL UNIQUE,
    request_hash VARCHAR(128) NOT NULL,
    amount BIGINT NOT NULL CHECK (amount > 0),
    refunded_amount BIGINT NOT NULL DEFAULT 0 CHECK (refunded_amount BETWEEN 0 AND amount),
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'APPROVED', 'DECLINED', 'CANCELED', 'REVERSED')),
    decline_reason VARCHAR(32),
    requested_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deadline_at TIMESTAMPTZ NOT NULL,
    CHECK (deadline_at > requested_at),
    CHECK ((status = 'CANCELED') = (refunded_amount = amount))
);

CREATE INDEX payment_authorization_card_history_idx
    ON payment_authorization (card_id, requested_at DESC);

CREATE INDEX payment_authorization_pending_deadline_idx
    ON payment_authorization (deadline_at) WHERE status = 'PENDING';

CREATE TABLE payment_split (
    authorization_id BIGINT NOT NULL REFERENCES payment_authorization (id),
    member_id BIGINT NOT NULL,
    account_id BIGINT NOT NULL,
    split_ratio SMALLINT NOT NULL CHECK (split_ratio BETWEEN 0 AND 100),
    planned_amount BIGINT NOT NULL CHECK (planned_amount >= 0),
    actual_debit_amount BIGINT NOT NULL CHECK (actual_debit_amount >= 0),
    PRIMARY KEY (authorization_id, member_id),
    FOREIGN KEY (account_id, member_id) REFERENCES account (id, owner_member_id)
);

CREATE TABLE ledger_transaction (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transaction_no VARCHAR(64) NOT NULL UNIQUE,
    type VARCHAR(24) NOT NULL,
    reference_type VARCHAR(32) NOT NULL,
    reference_id BIGINT NOT NULL,
    business_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (type, reference_type, reference_id)
);

CREATE TABLE ledger_entry (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transaction_id BIGINT NOT NULL REFERENCES ledger_transaction (id),
    account_id BIGINT NOT NULL REFERENCES account (id),
    amount BIGINT NOT NULL CHECK (amount <> 0)
);
