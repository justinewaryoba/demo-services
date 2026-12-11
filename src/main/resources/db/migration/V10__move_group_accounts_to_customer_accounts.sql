-- Group accounts are now stored as rows in customer_accounts (linked via group_id)
-- instead of the account_number / account_name columns on the groups table.

ALTER TABLE customer_accounts
    ADD COLUMN IF NOT EXISTS group_id BIGINT;

-- Accounts may now belong to a group instead of a customer, so customer_id is optional.
ALTER TABLE customer_accounts
    ALTER COLUMN customer_id DROP NOT NULL;

ALTER TABLE customer_accounts
    ADD CONSTRAINT FK_CUSTOMER_ACCOUNTS_ON_GROUP FOREIGN KEY (group_id) REFERENCES groups (id);

INSERT INTO customer_accounts (
    id,
    created_at,
    updated_at,
    deleted_at,
    bank_name,
    branch_code,
    account_number,
    account_type,
    account_holder_name,
    is_verified,
    currency_type,
    customer_id,
    group_id,
    account_class
)
SELECT nextval('customer_accounts_seq'),
       COALESCE(g.created_at, CURRENT_TIMESTAMP),
       COALESCE(g.updated_at, CURRENT_TIMESTAMP),
       NULL,
       'NMB BANK',
       g.branch_code,
       g.account_number,
       'JOINT',
       COALESCE(NULLIF(TRIM(g.account_name), ''), g.name),
       FALSE,
       'TZS',
       NULL,
       g.id,
       NULL
FROM groups g
WHERE g.account_number IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM customer_accounts ca
      WHERE ca.group_id = g.id
        AND ca.account_number = g.account_number
  );

ALTER TABLE groups DROP COLUMN IF EXISTS account_number;
ALTER TABLE groups DROP COLUMN IF EXISTS account_name;
