CREATE TABLE payments
(
    id                  UUID PRIMARY KEY,
    source_account      VARCHAR(50)    NOT NULL,
    destination_account VARCHAR(50)    NOT NULL,
    amount              NUMERIC(19, 4) NOT NULL,
    tax_amount          NUMERIC(19, 4) NOT NULL,
    bank_settled_amount NUMERIC(19, 4) NULL,
    currency            VARCHAR(3)     NOT NULL,
    status              VARCHAR(30)    NOT NULL,
    bank_reference      VARCHAR(100)   NULL,
    reversal_attempts   INT            NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ    NOT NULL,

    CONSTRAINT chk_payments_amount_positive    CHECK (amount > 0),
    CONSTRAINT chk_payments_tax_non_negative   CHECK (tax_amount >= 0),
    CONSTRAINT chk_payments_different_accounts CHECK (source_account <> destination_account),
    CONSTRAINT chk_payments_reversal_attempts  CHECK (reversal_attempts BETWEEN 0 AND 3)
);

CREATE TABLE payment_audit_events
(
    id          BIGSERIAL PRIMARY KEY,
    payment_id  UUID        NOT NULL,
    from_status VARCHAR(30) NULL,
    to_status   VARCHAR(30) NOT NULL,
    actor       VARCHAR(50) NOT NULL,
    reason      TEXT        NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT fk_audit_events_payment
        FOREIGN KEY (payment_id)
            REFERENCES payments (id)
            ON DELETE RESTRICT
);

CREATE INDEX idx_payment_audit_events_payment_id_occurred_at
    ON payment_audit_events (payment_id, occurred_at ASC);
