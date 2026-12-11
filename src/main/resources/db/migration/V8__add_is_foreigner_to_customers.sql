ALTER TABLE customers
    ADD COLUMN is_foreigner BOOLEAN DEFAULT FALSE NOT NULL;

CREATE SEQUENCE IF NOT EXISTS foreigner_customer_mapping_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE foreigner_customer_mapping
(
    id               BIGINT                      NOT NULL,
    created_at       TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at       TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at       TIMESTAMP WITHOUT TIME ZONE,
    customer_id      BIGINT                      NOT NULL,
    duration_of_stay VARCHAR(255),
    physical_address VARCHAR(255),
    local_contact_name VARCHAR(255),
    local_contact_phone VARCHAR(255),
    foreigner_status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT pk_foreigner_customer_mapping PRIMARY KEY (id),
    CONSTRAINT uk_foreigner_customer_mapping_customer UNIQUE (customer_id)
);


ALTER TABLE foreigner_customer_mapping
    ADD CONSTRAINT fk_foreigner_customer_mapping_customer FOREIGN KEY (customer_id) REFERENCES customers (id);
