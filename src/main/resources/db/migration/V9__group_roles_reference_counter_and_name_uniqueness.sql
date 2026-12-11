CREATE SEQUENCE IF NOT EXISTS group_reference_counters_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE group_reference_counters
(
    id             BIGINT     NOT NULL,
    reference_year VARCHAR(2) NOT NULL,
    last_value     BIGINT     NOT NULL,
    CONSTRAINT pk_group_reference_counters PRIMARY KEY (id)
);

ALTER TABLE group_reference_counters
    ADD CONSTRAINT uc_group_reference_counters_reference_year UNIQUE (reference_year);

ALTER TABLE group_members
    ADD COLUMN role VARCHAR(30);

ALTER TABLE group_members
    ALTER COLUMN role SET DEFAULT 'MEMBER';

UPDATE group_members
SET role = 'MEMBER'
WHERE role IS NULL;

ALTER TABLE group_members
    ALTER COLUMN role SET NOT NULL;

ALTER TABLE groups
    DROP CONSTRAINT IF EXISTS uc_groups_phone_number;

CREATE TABLE IF NOT EXISTS group_name_normalization_audit
(
    group_id          BIGINT                      NOT NULL,
    old_name          VARCHAR(200)                NOT NULL,
    new_name          VARCHAR(255)                NOT NULL,
    normalized_name   VARCHAR(200)                NOT NULL,
    migration_version VARCHAR(20)                 NOT NULL,
    created_at        TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_group_name_normalization_audit PRIMARY KEY (group_id)
);

WITH duplicate_names AS (
    SELECT id,
           name,
           ROW_NUMBER() OVER (PARTITION BY LOWER(TRIM(name)) ORDER BY id) AS row_num
    FROM groups
)
INSERT INTO group_name_normalization_audit (
    group_id,
    old_name,
    new_name,
    normalized_name,
    migration_version
)
SELECT id,
       name,
       CONCAT(LEFT(name, GREATEST(1, 199 - LENGTH(id::TEXT))), '-', id),
       LOWER(TRIM(name)),
       'V9'
FROM duplicate_names
WHERE row_num > 1
ON CONFLICT (group_id) DO NOTHING;

WITH duplicate_names AS (
    SELECT id,
           name,
           ROW_NUMBER() OVER (PARTITION BY LOWER(TRIM(name)) ORDER BY id) AS row_num
    FROM groups
)
UPDATE groups g
SET name = CONCAT(LEFT(g.name, GREATEST(1, 199 - LENGTH(g.id::TEXT))), '-', g.id)
FROM duplicate_names d
WHERE g.id = d.id
  AND d.row_num > 1;

ALTER TABLE groups
    ADD CONSTRAINT uc_groups_name UNIQUE (name);

