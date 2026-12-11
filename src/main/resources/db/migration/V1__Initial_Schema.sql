CREATE SEQUENCE IF NOT EXISTS addresses_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS branches_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS customer_accounts_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS customer_identifications_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS customers_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS districts_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS email_addresses_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS employment_info_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS nationalities_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS nmb_accounts_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS partner_accounts_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS partners_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS phone_numbers_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS regions_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS wards_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS relatives_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS customer_relationships_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS contact_persons_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS organization_details_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS customer_documents_seq START WITH 1 INCREMENT BY 50;

CREATE SEQUENCE IF NOT EXISTS account_change_requests_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE addresses
(
    id             BIGINT                      NOT NULL,
    created_at     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at     TIMESTAMP WITHOUT TIME ZONE,
    street         VARCHAR(255),
    house_number   VARCHAR(255),
    postal_address VARCHAR(255),
    address_type   VARCHAR(255)                NOT NULL,
    ward_id        BIGINT,
    customer_id    BIGINT                      NOT NULL,
    CONSTRAINT pk_addresses PRIMARY KEY (id)
);

CREATE TABLE branches
(
    id         BIGINT                      NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at TIMESTAMP WITHOUT TIME ZONE,
    name       VARCHAR(255)                NOT NULL,
    code       VARCHAR(255)                NOT NULL,
    CONSTRAINT pk_branches PRIMARY KEY (id)
);

CREATE TABLE customer_accounts
(
    id                  BIGINT                      NOT NULL,
    created_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at          TIMESTAMP WITHOUT TIME ZONE,
    bank_name           VARCHAR(255)                NOT NULL,
    branch_code         VARCHAR(255),
    account_number      VARCHAR(255),
    account_type        VARCHAR(255)                NOT NULL,
    account_holder_name VARCHAR(255)                NOT NULL,
    is_verified         BOOLEAN DEFAULT FALSE       NOT NULL,
    currency_type       VARCHAR(255)                NOT NULL,
    customer_id         BIGINT                      NOT NULL,
    CONSTRAINT pk_customer_accounts PRIMARY KEY (id)
);

CREATE TABLE customer_identifications
(
    id          BIGINT                      NOT NULL,
    created_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at  TIMESTAMP WITHOUT TIME ZONE,
    id_number   VARCHAR(255)                NOT NULL,
    id_type     VARCHAR(255)                NOT NULL,
    id_url      VARCHAR(255),
    customer_id BIGINT                      NOT NULL,
    CONSTRAINT pk_customer_identifications PRIMARY KEY (id)
);

CREATE TABLE customers
(
    id                             BIGINT                      NOT NULL,
    first_name                     VARCHAR(255),
    last_name                      VARCHAR(255),
    middle_name                    VARCHAR(255),
    created_at                     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at                     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at                     TIMESTAMP WITHOUT TIME ZONE,
    client_type                    VARCHAR(255)                NOT NULL,
    client_title                   VARCHAR(255),
    language                       VARCHAR(255),
    branch_code                    VARCHAR(255),
    id_pdf_url                     VARCHAR(255),
    nationality_id                 BIGINT,
    marital_status                 VARCHAR(255),
    disability_status              VARCHAR(255),
    image_url                      VARCHAR(255),
    status                         VARCHAR(255),
    is_nmb_customer                BOOLEAN DEFAULT FALSE,
    gender                         VARCHAR(255),
    related_party_and_relationship VARCHAR(255),
    date_of_birth                  TIMESTAMP WITHOUT TIME ZONE,
    user_number                    TEXT GENERATED ALWAYS AS ('BA-' || lpad(id::text, 8, '0')) STORED,
    username                       VARCHAR(255),
    place_of_birth                 VARCHAR(255),
    created_by_full_name           VARCHAR(255),
    created_by_username            VARCHAR(255),
    created_by_business_unit_name  VARCHAR(255),
    organization_name              VARCHAR(255),
    is_vat_exempted                BOOLEAN DEFAULT FALSE,
    CONSTRAINT pk_customers PRIMARY KEY (id)
);

CREATE TABLE districts
(
    id         BIGINT                      NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at TIMESTAMP WITHOUT TIME ZONE,
    name       VARCHAR(255)                NOT NULL,
    napa_id    VARCHAR(255)                NOT NULL,
    postcode   VARCHAR(255),
    region_id  BIGINT,
    CONSTRAINT pk_districts PRIMARY KEY (id)
);

CREATE TABLE email_addresses
(
    id          BIGINT                      NOT NULL,
    created_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at  TIMESTAMP WITHOUT TIME ZONE,
    email       VARCHAR(255)                NOT NULL,
    email_type  VARCHAR(255)                NOT NULL,
    customer_id BIGINT                      NOT NULL,
    CONSTRAINT pk_email_addresses PRIMARY KEY (id)
);

CREATE TABLE employment_info
(
    id                  BIGINT                      NOT NULL,
    created_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at          TIMESTAMP WITHOUT TIME ZONE,
    employer_name       VARCHAR(255),
    employer_contact    VARCHAR(255),
    occupation          VARCHAR(255),
    employment_status   VARCHAR(255),
    employment_duration VARCHAR(255),
    customer_id         BIGINT,
    CONSTRAINT pk_employment_info PRIMARY KEY (id)
);

CREATE TABLE nationalities
(
    id         BIGINT                      NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at TIMESTAMP WITHOUT TIME ZONE,
    name       VARCHAR(255)                NOT NULL,
    code       VARCHAR(255)                NOT NULL,
    iso_code   VARCHAR(255)                NOT NULL,
    country    VARCHAR(255),
    CONSTRAINT pk_nationalities PRIMARY KEY (id)
);

CREATE TABLE nmb_accounts
(
    id             BIGINT                      NOT NULL,
    created_at     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at     TIMESTAMP WITHOUT TIME ZONE,
    account_name   VARCHAR(255)                NOT NULL,
    account_number VARCHAR(255)                NOT NULL,
    account_nature VARCHAR(255)                NOT NULL,
    currency       VARCHAR(255)                NOT NULL,
    status         VARCHAR(255)                NOT NULL,
    CONSTRAINT pk_nmb_accounts PRIMARY KEY (id)
);

CREATE TABLE partner_accounts
(
    id                  BIGINT                      NOT NULL,
    created_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at          TIMESTAMP WITHOUT TIME ZONE,
    partner_id          BIGINT                      NOT NULL,
    account_name        VARCHAR(255)                NOT NULL,
    account_number      VARCHAR(255)                NOT NULL,
    account_nature      VARCHAR(255)                NOT NULL,
    account_description VARCHAR(255),
    currency            VARCHAR(255)                NOT NULL,
    status              VARCHAR(255)                NOT NULL,
    remarks             VARCHAR(255),
    CONSTRAINT pk_partner_accounts PRIMARY KEY (id)
);

CREATE TABLE partners
(
    id                  BIGINT                      NOT NULL,
    created_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at          TIMESTAMP WITHOUT TIME ZONE,
    name                VARCHAR(255)                NOT NULL,
    logo_url            VARCHAR(255),
    email               VARCHAR(255),
    phone_number        VARCHAR(255),
    registration_date   TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    registration_number VARCHAR(255)                NOT NULL,
    insurer_code        VARCHAR(255)                NOT NULL,
    partner_type        VARCHAR(255),
    status              VARCHAR(255),
    tira_code           VARCHAR(15),
    CONSTRAINT pk_partners PRIMARY KEY (id)
);

CREATE TABLE phone_numbers
(
    id          BIGINT                      NOT NULL,
    created_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at  TIMESTAMP WITHOUT TIME ZONE,
    number      VARCHAR(255)                NOT NULL,
    phone_type  VARCHAR(255)                NOT NULL,
    customer_id BIGINT                      NOT NULL,
    CONSTRAINT pk_phone_numbers PRIMARY KEY (id)
);

CREATE TABLE regions
(
    id         BIGINT                      NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at TIMESTAMP WITHOUT TIME ZONE,
    name       VARCHAR(255)                NOT NULL,
    napa_id    VARCHAR(255)                NOT NULL,
    postcode   VARCHAR(255),
    CONSTRAINT pk_regions PRIMARY KEY (id)
);

CREATE TABLE wards
(
    id          BIGINT                      NOT NULL,
    created_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at  TIMESTAMP WITHOUT TIME ZONE,
    name        VARCHAR(255)                NOT NULL,
    napa_id     VARCHAR(255)                NOT NULL,
    postcode    VARCHAR(255),
    district_id BIGINT,
    CONSTRAINT pk_wards PRIMARY KEY (id)
);

CREATE TABLE relatives
(
    id                BIGINT                      NOT NULL,
    first_name        VARCHAR(255)                NOT NULL,
    last_name         VARCHAR(255)                NOT NULL,
    middle_name       VARCHAR(255),
    created_at        TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at        TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at        TIMESTAMP WITHOUT TIME ZONE,
    customer_id       BIGINT                      NOT NULL,
    address           VARCHAR(50),
    gender            VARCHAR(10)                 NOT NULL,
    date_of_birth     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    id_type           VARCHAR(20),
    id_number         VARCHAR(50),
    phone_number      VARCHAR(20),
    relationship_id   BIGINT,
    dependent_number  VARCHAR(20),
    CONSTRAINT pk_relatives PRIMARY KEY (id)
);

CREATE TABLE customer_relationships
(
    id            BIGINT                      NOT NULL,
    created_at    TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at    TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at    TIMESTAMP WITHOUT TIME ZONE,
    name          VARCHAR(30)                 NOT NULL,
    nhif_id       VARCHAR(30),
    description   VARCHAR(100),
    relation_type VARCHAR(15),
    CONSTRAINT pk_customer_relationships PRIMARY KEY (id)
);

CREATE TABLE contact_persons
(
    id          BIGINT                      NOT NULL,
    created_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at  TIMESTAMP WITHOUT TIME ZONE,
    full_name   VARCHAR(255)                NOT NULL,
    email       VARCHAR(255),
    phone       VARCHAR(255)                NOT NULL,
    partner_id  BIGINT,
    customer_id BIGINT,
    CONSTRAINT pk_contact_persons PRIMARY KEY (id)
);

CREATE TABLE organization_details
(
    id                      BIGINT                      NOT NULL,
    created_at              TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at              TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at              TIMESTAMP WITHOUT TIME ZONE,
    registration_date       TIMESTAMP WITHOUT TIME ZONE,
    registration_number     VARCHAR(255)                NOT NULL,
    business_type           VARCHAR(255),
    vrn_number              VARCHAR(255),
    country_of_registration BIGINT,
    customer_id             BIGINT,
    CONSTRAINT pk_organization_details PRIMARY KEY (id)
);

CREATE TABLE customer_documents
(
    id            BIGINT                      NOT NULL,
    file_id       BIGINT                      NOT NULL,
    file_url      TEXT                        NOT NULL,
    document_type VARCHAR(255)                NOT NULL,
    customer_id   BIGINT                      NOT NULL,
    created_at    TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at    TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at    TIMESTAMP WITHOUT TIME ZONE,
    CONSTRAINT pk_customer_documents PRIMARY KEY (id)
);

CREATE TABLE account_change_requests
(
    id                  BIGINT                      NOT NULL,
    created_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at          TIMESTAMP WITHOUT TIME ZONE,
    currency            VARCHAR(5)                  NOT NULL,
    account_name        VARCHAR(100)                NOT NULL,
    account_number      VARCHAR(20)                 NOT NULL,
    account_nature      VARCHAR(10)                 NOT NULL,
    created_by          VARCHAR(50)                 NOT NULL,
    reviewed_by         VARCHAR(50),
    account_description VARCHAR(255),
    remarks             VARCHAR(255),
    status              VARCHAR(20)                 NOT NULL,
    nmb_account_id      BIGINT,
    partner_account_id  BIGINT,
    CONSTRAINT pk_account_change_requests PRIMARY KEY (id)
);

ALTER TABLE branches
    ADD CONSTRAINT uc_branches_code UNIQUE (code);

ALTER TABLE customer_identifications
    ADD CONSTRAINT uc_customer_identifications_id_number UNIQUE (id_number);

ALTER TABLE customers
    ADD CONSTRAINT uc_customers_username UNIQUE (username);

ALTER TABLE districts
    ADD CONSTRAINT uc_districts_napa UNIQUE (napa_id);

ALTER TABLE employment_info
    ADD CONSTRAINT uc_employment_info_customer UNIQUE (customer_id);

ALTER TABLE nationalities
    ADD CONSTRAINT uc_nationalities_code UNIQUE (code);

ALTER TABLE nationalities
    ADD CONSTRAINT uc_nationalities_iso_code UNIQUE (iso_code);

ALTER TABLE nationalities
    ADD CONSTRAINT uc_nationalities_name UNIQUE (name);

ALTER TABLE partners
    ADD CONSTRAINT uc_partners_insurer_code UNIQUE (insurer_code);

ALTER TABLE partners
    ADD CONSTRAINT uc_partners_registration_number UNIQUE (registration_number);

ALTER TABLE phone_numbers
    ADD CONSTRAINT uc_phone_numbers_number UNIQUE (number);

ALTER TABLE regions
    ADD CONSTRAINT uc_regions_napa UNIQUE (napa_id);

ALTER TABLE wards
    ADD CONSTRAINT uc_wards_napa UNIQUE (napa_id);

ALTER TABLE contact_persons
    ADD CONSTRAINT uc_contact_persons_customer UNIQUE (customer_id);

ALTER TABLE organization_details
    ADD CONSTRAINT uc_organization_details_registration_number UNIQUE (registration_number);

ALTER TABLE organization_details
    ADD CONSTRAINT uc_organization_details_vrn_number UNIQUE (vrn_number);

ALTER TABLE addresses
    ADD CONSTRAINT FK_ADDRESSES_ON_CUSTOMER FOREIGN KEY (customer_id) REFERENCES customers (id);

ALTER TABLE addresses
    ADD CONSTRAINT FK_ADDRESSES_ON_WARD FOREIGN KEY (ward_id) REFERENCES wards (id);

ALTER TABLE customers
    ADD CONSTRAINT FK_CUSTOMERS_ON_NATIONALITY FOREIGN KEY (nationality_id) REFERENCES nationalities (id);

ALTER TABLE customer_accounts
    ADD CONSTRAINT FK_CUSTOMER_ACCOUNTS_ON_CUSTOMER FOREIGN KEY (customer_id) REFERENCES customers (id);

ALTER TABLE customer_identifications
    ADD CONSTRAINT FK_CUSTOMER_IDENTIFICATIONS_ON_CUSTOMER FOREIGN KEY (customer_id) REFERENCES customers (id);

ALTER TABLE districts
    ADD CONSTRAINT FK_DISTRICTS_ON_REGION FOREIGN KEY (region_id) REFERENCES regions (id);

ALTER TABLE email_addresses
    ADD CONSTRAINT FK_EMAIL_ADDRESSES_ON_CUSTOMER FOREIGN KEY (customer_id) REFERENCES customers (id);

ALTER TABLE employment_info
    ADD CONSTRAINT FK_EMPLOYMENT_INFO_ON_CUSTOMER FOREIGN KEY (customer_id) REFERENCES customers (id);

ALTER TABLE partner_accounts
    ADD CONSTRAINT FK_PARTNER_ACCOUNTS_ON_PARTNER FOREIGN KEY (partner_id) REFERENCES partners (id);

ALTER TABLE phone_numbers
    ADD CONSTRAINT FK_PHONE_NUMBERS_ON_CUSTOMER FOREIGN KEY (customer_id) REFERENCES customers (id);

ALTER TABLE wards
    ADD CONSTRAINT FK_WARDS_ON_DISTRICT FOREIGN KEY (district_id) REFERENCES districts (id);

ALTER TABLE relatives
    ADD CONSTRAINT FK_RELATIVES_ON_CUSTOMER FOREIGN KEY (customer_id) REFERENCES customers (id);

ALTER TABLE relatives
    ADD CONSTRAINT FK_RELATIVES_ON_RELATIONSHIP FOREIGN KEY (relationship_id) REFERENCES customer_relationships (id);

ALTER TABLE contact_persons
    ADD CONSTRAINT FK_CONTACT_PERSONS_ON_CUSTOMER FOREIGN KEY (customer_id) REFERENCES customers (id);

ALTER TABLE contact_persons
    ADD CONSTRAINT FK_CONTACT_PERSONS_ON_PARTNER FOREIGN KEY (partner_id) REFERENCES partners (id);

ALTER TABLE organization_details
    ADD CONSTRAINT FK_ORGANIZATION_DETAILS_ON_COUNTRY_OF_REGISTRATION FOREIGN KEY (country_of_registration) REFERENCES nationalities (id);

ALTER TABLE organization_details
    ADD CONSTRAINT FK_ORGANIZATION_DETAILS_ON_CUSTOMER FOREIGN KEY (customer_id) REFERENCES customers (id);

ALTER TABLE customer_documents
    ADD CONSTRAINT FK_CUSTOMER_DOCUMENTS_ON_CUSTOMER FOREIGN KEY (customer_id) REFERENCES customers (id);

ALTER TABLE account_change_requests
    ADD CONSTRAINT FK_ACCOUNT_CHANGE_REQUESTS_ON_NMB_ACCOUNT FOREIGN KEY (nmb_account_id) REFERENCES nmb_accounts (id);

ALTER TABLE account_change_requests
    ADD CONSTRAINT FK_ACCOUNT_CHANGE_REQUESTS_ON_PARTNER_ACCOUNT FOREIGN KEY (partner_account_id) REFERENCES partner_accounts (id);

CREATE UNIQUE INDEX ux_customers_user_number ON customers(user_number);

CREATE INDEX idx_customer_documents_customer_id ON customer_documents(customer_id);
