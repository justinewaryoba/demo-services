ALTER TABLE customersdb.customers
    ADD COLUMN IF NOT EXISTS pipeline_creation_run_id uuid;
