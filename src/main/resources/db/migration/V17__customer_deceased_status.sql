ALTER TABLE customers
    ADD COLUMN is_deceased BOOLEAN NOT NULL DEFAULT FALSE;

CREATE SEQUENCE customer_deceased_status_requests_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE customer_deceased_status_requests
(
    id               BIGINT                      NOT NULL,
    created_at       TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at       TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at       TIMESTAMP WITHOUT TIME ZONE,
    customer_id      BIGINT                      NOT NULL,
    action           VARCHAR(20)                 NOT NULL,
    source           VARCHAR(20)                 NOT NULL,
    status           VARCHAR(20)                 NOT NULL,
    file_id          BIGINT                      NOT NULL,
    file_url         VARCHAR(1000)               NOT NULL,
    source_reference VARCHAR(100),
    reason           VARCHAR(255)                NOT NULL,
    remarks          VARCHAR(255),
    created_by       VARCHAR(50)                 NOT NULL,
    reviewed_by      VARCHAR(50),
    CONSTRAINT pk_customer_deceased_status_requests PRIMARY KEY (id),
    CONSTRAINT fk_customer_deceased_status_requests_customer
        FOREIGN KEY (customer_id) REFERENCES customers (id),
    CONSTRAINT chk_customer_deceased_status_requests_source_reference
        CHECK ((source = 'AUTOMATIC' AND source_reference IS NOT NULL) OR source = 'MANUAL')
);


CREATE INDEX idx_customer_deceased_status_requests_customer_id
    ON customer_deceased_status_requests (customer_id, id DESC);

CREATE UNIQUE INDEX idx_customer_deceased_status_requests_single_open
    ON customer_deceased_status_requests (customer_id)
    WHERE status IN ('PENDING', 'REVISION_REQUESTED') AND deleted_at IS NULL;

CREATE UNIQUE INDEX idx_customer_deceased_status_requests_automatic_source
    ON customer_deceased_status_requests (customer_id, source_reference)
    WHERE source = 'AUTOMATIC' AND deleted_at IS NULL;

CREATE SEQUENCE IF NOT EXISTS customer_deceased_status_revisions_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE customer_deceased_status_revisions
(
    id           BIGINT                       NOT NULL,
    created_at   TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at   TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at   TIMESTAMP WITHOUT TIME ZONE,
    request_id   BIGINT                       NOT NULL,
    status       VARCHAR(20)                  NOT NULL,
    remarks      VARCHAR(255)                 NOT NULL,
    file_id      BIGINT,
    file_url     VARCHAR(1000),
    revised_by   VARCHAR(100)                 NOT NULL,
    CONSTRAINT pk_customer_deceased_status_revisions PRIMARY KEY (id),
    CONSTRAINT fk_customer_deceased_status_revisions_request
        FOREIGN KEY (request_id) REFERENCES customer_deceased_status_requests (id)
);

CREATE INDEX idx_customer_deceased_status_revisions_request_id
    ON customer_deceased_status_revisions (request_id, id);

CREATE SEQUENCE IF NOT EXISTS zones_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE zones
(
    id         BIGINT                      NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at TIMESTAMP WITHOUT TIME ZONE,
    code       VARCHAR(255)                NOT NULL,
    name       VARCHAR(255)                NOT NULL,
    CONSTRAINT pk_zones PRIMARY KEY (id)
);

ALTER TABLE zones ADD CONSTRAINT uc_zones_code UNIQUE (code);

ALTER TABLE branches ADD COLUMN zone_id BIGINT;

ALTER TABLE branches ADD CONSTRAINT FK_BRANCHES_ON_ZONE FOREIGN KEY (zone_id) REFERENCES zones (id);
