-- Data-integrity guards at the database level (the application enforces the same rules, this is the safety net).
ALTER TABLE accounts
    ADD CONSTRAINT chk_accounts_balance_non_negative CHECK (balance >= 0);

ALTER TABLE transactions
    ADD CONSTRAINT chk_transactions_amount_positive CHECK (amount > 0);

-- The entity declares created_at as non-nullable; make the schema agree.
UPDATE accounts SET created_at = CURRENT_TIMESTAMP WHERE created_at IS NULL;
ALTER TABLE accounts ALTER COLUMN created_at SET NOT NULL;

-- Stale-PENDING recovery job (status + created_at) and the search endpoints (created_at ordering/filtering).
CREATE INDEX IF NOT EXISTS idx_transactions_status_created_at
    ON transactions(transaction_status, created_at);

CREATE INDEX IF NOT EXISTS idx_transactions_created_at
    ON transactions(created_at);
