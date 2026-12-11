-- Lookup indexes used by the NMB customer find-or-create endpoint.
-- IF NOT EXISTS keeps this migration safe where the indexes were created manually.

CREATE INDEX IF NOT EXISTS idx_customer_accounts_account_number
    ON customersdb.customer_accounts (account_number);

CREATE INDEX IF NOT EXISTS idx_phone_numbers_customer_type_latest
    ON customersdb.phone_numbers (customer_id, phone_type, id DESC);
