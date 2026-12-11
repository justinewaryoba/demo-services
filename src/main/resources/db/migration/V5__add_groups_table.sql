CREATE SEQUENCE IF NOT EXISTS group_members_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS groups_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE group_members
(
    id          BIGINT                      NOT NULL,
    created_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at  TIMESTAMP WITHOUT TIME ZONE,
    group_id    BIGINT                      NOT NULL,
    customer_id BIGINT                      NOT NULL,
    joined_at   TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    added_by    VARCHAR(120),
    CONSTRAINT pk_group_members PRIMARY KEY (id)
);

CREATE TABLE groups
(
    id                  BIGINT                      NOT NULL,
    created_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at          TIMESTAMP WITHOUT TIME ZONE,
    name                VARCHAR(200)                NOT NULL,
    street              VARCHAR(150),
    member_count        BIGINT,
    reference           VARCHAR(255)                NOT NULL,
    created_by          VARCHAR(255),
    updated_by          VARCHAR(120),
    description         VARCHAR(500),
    branch_code         VARCHAR(10),
    branch_name         VARCHAR(150),
    district_id         BIGINT                      NOT NULL,
    email               VARCHAR(100),
    phone_number        VARCHAR(20),
    status              VARCHAR(255)                NOT NULL,
    registration_number VARCHAR(150),
    account_number      VARCHAR(25),
    account_name      VARCHAR(100),
    CONSTRAINT pk_groups PRIMARY KEY (id)
);

ALTER TABLE customers
    ADD COLUMN IF NOT EXISTS has_complete_kyc BOOLEAN;

UPDATE customers
SET has_complete_kyc = CASE
    WHEN UPPER(COALESCE(status, '')) = 'ACTIVE' THEN TRUE
    ELSE FALSE
END
WHERE has_complete_kyc IS NULL;

ALTER TABLE customers
    ALTER COLUMN has_complete_kyc SET DEFAULT FALSE;

ALTER TABLE customers
    ALTER COLUMN has_complete_kyc SET NOT NULL;

ALTER TABLE groups ADD CONSTRAINT uc_groups_phone_number UNIQUE (phone_number);

ALTER TABLE groups ADD CONSTRAINT uc_groups_reference UNIQUE (reference);

ALTER TABLE groups ADD CONSTRAINT uc_groups_registration_number UNIQUE (registration_number);

ALTER TABLE group_members ADD CONSTRAINT uq_group_members_group_customer UNIQUE (group_id, customer_id);

ALTER TABLE groups ADD CONSTRAINT FK_GROUPS_ON_DISTRICT FOREIGN KEY (district_id) REFERENCES districts (id);

ALTER TABLE group_members ADD CONSTRAINT FK_GROUP_MEMBERS_ON_CUSTOMER FOREIGN KEY (customer_id) REFERENCES customers (id);

ALTER TABLE group_members ADD CONSTRAINT FK_GROUP_MEMBERS_ON_GROUP FOREIGN KEY (group_id) REFERENCES groups (id);
