-- Build without blocking customer writes while production serves traffic.
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_customers_incomplete_list
    ON customersdb.customers (client_type, created_at)
    WHERE is_foreigner = FALSE
      AND (has_complete_kyc = FALSE OR status = 'PENDING');
