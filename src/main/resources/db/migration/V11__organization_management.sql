
-- Keep the legacy organization_member table created by V7 if it exists.
-- Current organization management uses organization_members below, but dropping
-- the legacy table here would erase data in environments that already used it.

-- Sequences ----------------------------------------------------------------
CREATE SEQUENCE IF NOT EXISTS organizations_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE IF NOT EXISTS organization_members_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE IF NOT EXISTS organization_reference_counters_seq START WITH 1 INCREMENT BY 50;


CREATE TABLE organizations
(
    id                         BIGINT                      NOT NULL,
    created_at                 TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at                 TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at                 TIMESTAMP WITHOUT TIME ZONE,
    name                       VARCHAR(200)                NOT NULL,
    registration_number        VARCHAR(150),
    phone_number               VARCHAR(20),
    email                      VARCHAR(100),
    reference                  VARCHAR(50)                 NOT NULL,
    address                    VARCHAR(255),
    created_by                 VARCHAR(120),
    updated_by                 VARCHAR(120),
    status                     VARCHAR(50)                 NOT NULL,
    business_type              VARCHAR(255),
    contact_person_full_name   VARCHAR(255),
    contact_person_phone       VARCHAR(20),
    contact_person_email       VARCHAR(100),
    registration_date          TIMESTAMP WITHOUT TIME ZONE,
    vrn_number                 VARCHAR(50),
    country_of_registration_id BIGINT,
    residential_house_number   VARCHAR(50),
    residential_postal_address VARCHAR(50),
    residential_ward_id        BIGINT,
    CONSTRAINT pk_organizations PRIMARY KEY (id)
);

ALTER TABLE organizations
    ADD CONSTRAINT uc_organizations_reference UNIQUE (reference);

ALTER TABLE organizations
    ADD CONSTRAINT uc_organizations_name UNIQUE (name);

ALTER TABLE organizations
    ADD CONSTRAINT uc_organizations_registration_number UNIQUE (registration_number);


CREATE TABLE organization_reference_counters
(
    id             BIGINT     NOT NULL,
    reference_year VARCHAR(2) NOT NULL,
    last_value     BIGINT     NOT NULL,
    CONSTRAINT pk_organization_reference_counters PRIMARY KEY (id)
);

ALTER TABLE organization_reference_counters
    ADD CONSTRAINT uc_organization_reference_counters_reference_year UNIQUE (reference_year);


CREATE TABLE organization_members
(
    id              BIGINT                      NOT NULL,
    created_at      TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at      TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at      TIMESTAMP WITHOUT TIME ZONE,
    organization_id BIGINT                      NOT NULL,
    customer_id     BIGINT                      NOT NULL,
    role            VARCHAR(30)                 NOT NULL,
    added_by        VARCHAR(120),
    CONSTRAINT pk_organization_members PRIMARY KEY (id)
);

ALTER TABLE organization_members
    ADD CONSTRAINT uq_organization_members_org_customer UNIQUE (organization_id, customer_id);


ALTER TABLE organizations
    ADD CONSTRAINT fk_organizations_country_of_registration
        FOREIGN KEY (country_of_registration_id) REFERENCES nationalities (id);

ALTER TABLE organizations
    ADD CONSTRAINT fk_organizations_residential_ward
        FOREIGN KEY (residential_ward_id) REFERENCES wards (id);

ALTER TABLE organization_members
    ADD CONSTRAINT fk_organization_members_org
        FOREIGN KEY (organization_id) REFERENCES organizations (id);

ALTER TABLE organization_members
    ADD CONSTRAINT fk_organization_members_customer
        FOREIGN KEY (customer_id) REFERENCES customers (id);


CREATE INDEX idx_organization_members_org_id ON organization_members (organization_id);
CREATE INDEX idx_organization_members_customer_id ON organization_members (customer_id);


ALTER TABLE customer_accounts
    ADD COLUMN organization_id BIGINT;
ALTER TABLE customer_accounts
    ADD CONSTRAINT fk_customer_accounts_organization
        FOREIGN KEY (organization_id) REFERENCES organizations (id);
CREATE INDEX idx_customer_accounts_organization_id ON customer_accounts (organization_id);


-- Organization identifications are stored in the shared customer_identifications table.
ALTER TABLE customer_identifications
    ADD COLUMN organization_id BIGINT;
ALTER TABLE customer_identifications
    ALTER COLUMN customer_id DROP NOT NULL;
ALTER TABLE customer_identifications
    ADD CONSTRAINT fk_customer_identifications_organization
        FOREIGN KEY (organization_id) REFERENCES organizations (id);
CREATE INDEX idx_customer_identifications_organization_id ON customer_identifications (organization_id);

ALTER TABLE customer_identifications
    ADD CONSTRAINT chk_customer_identifications_owner
        CHECK ((customer_id IS NOT NULL) <> (organization_id IS NOT NULL));
