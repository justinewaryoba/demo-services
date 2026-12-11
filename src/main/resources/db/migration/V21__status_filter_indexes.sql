
CREATE INDEX IF NOT EXISTS idx_customers_deceased
    ON customers (id)
    WHERE COALESCE(is_deceased, FALSE);

CREATE INDEX IF NOT EXISTS idx_customers_status_kyc
    ON customers (status, (COALESCE(has_complete_kyc, FALSE)));

CREATE INDEX IF NOT EXISTS idx_groups_status
    ON groups (status);

CREATE INDEX IF NOT EXISTS idx_organizations_status
    ON organizations (status);
