CREATE SEQUENCE IF NOT EXISTS organization_member_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE organization_member
(
    id BIGINT NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at TIMESTAMP WITHOUT TIME ZONE,
    organization_customer_id BIGINT NOT NULL,
    member_customer_id BIGINT NOT NULL,
    role VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    joined_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    left_at TIMESTAMP WITHOUT TIME ZONE,
    created_by VARCHAR(120),
    updated_by VARCHAR(120),
    CONSTRAINT pk_organization_member PRIMARY KEY (id)
);

ALTER TABLE organization_member
    ADD CONSTRAINT uq_organization_member_org_customer UNIQUE (organization_customer_id, member_customer_id);

CREATE INDEX idx_organization_member_org_id ON organization_member (organization_customer_id);

ALTER TABLE organization_member
    ADD CONSTRAINT fk_organization_member_org_customer FOREIGN KEY (organization_customer_id) REFERENCES customers (id);

ALTER TABLE organization_member
    ADD CONSTRAINT fk_organization_member_member_customer FOREIGN KEY (member_customer_id) REFERENCES customers (id);
