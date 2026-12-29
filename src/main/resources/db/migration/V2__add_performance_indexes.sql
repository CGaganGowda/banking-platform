CREATE INDEX IF NOT EXISTS idx_accounts_customer_id
    ON accounts(customer_id);

CREATE INDEX IF NOT EXISTS idx_transactions_source_account_id
    ON transactions(source_account_id);

CREATE INDEX IF NOT EXISTS idx_transactions_destination_account_id
    ON transactions(destination_account_id);

CREATE INDEX IF NOT EXISTS idx_transactions_original_transaction_id
    ON transactions(original_transaction_id);