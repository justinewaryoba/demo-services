ALTER TABLE customer_identifications
    DROP CONSTRAINT IF EXISTS uc_customer_identifications_id_number;

CREATE UNIQUE INDEX IF NOT EXISTS uq_customer_identifications_customer_id_number
    ON customer_identifications (id_number)
    WHERE customer_id IS NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_customer_identifications_organization_id_number
    ON customer_identifications (id_number)
    WHERE organization_id IS NOT NULL;

-- Indexes supporting the customer statistics (per-segment counts and month/quarter trends)
-- and the segment list filters with the ?addedPeriod=THIS_MONTH|THIS_QUARTER (created_at) range,
-- keeping them efficient as the tables grow large.

-- created_at drives every segment list query (created_at >= :bound + ORDER BY created_at)
-- and the SUM(CASE WHEN created_at >= ...) trend aggregations.
CREATE INDEX IF NOT EXISTS idx_customers_created_at ON customers (created_at);

-- Narrows the customer segment predicates (residents / foreigners / incomplete-kyc) for
-- both the list filters and the statistics aggregations.
CREATE INDEX IF NOT EXISTS idx_customers_segment ON customers (is_foreigner, client_type, status);

CREATE INDEX IF NOT EXISTS idx_groups_created_at ON groups (created_at);

CREATE INDEX IF NOT EXISTS idx_organizations_created_at ON organizations (created_at);
