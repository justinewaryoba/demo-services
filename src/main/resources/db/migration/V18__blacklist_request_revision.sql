DROP INDEX idx_customer_blacklist_requests_single_pending;

CREATE UNIQUE INDEX idx_customer_blacklist_requests_single_open
    ON customer_blacklist_requests (customer_id, customer_type)
    WHERE status IN ('PENDING', 'REVISION_REQUESTED') AND deleted_at IS NULL;

CREATE SEQUENCE IF NOT EXISTS customer_blacklist_revisions_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE customer_blacklist_revisions
(
    id           BIGINT                      NOT NULL,
    created_at   TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at   TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at   TIMESTAMP WITHOUT TIME ZONE,
    request_id   BIGINT                      NOT NULL,
    status       VARCHAR(20)                 NOT NULL,
    remarks      VARCHAR(255)                NOT NULL,
    file_id      BIGINT,
    file_url     VARCHAR(1000),
    revised_by   VARCHAR(100)                NOT NULL,
    CONSTRAINT pk_customer_blacklist_revisions PRIMARY KEY (id),
    CONSTRAINT fk_customer_blacklist_revisions_request
        FOREIGN KEY (request_id) REFERENCES customer_blacklist_requests (id)
);

CREATE INDEX idx_customer_blacklist_revisions_request_id
    ON customer_blacklist_revisions (request_id, id);

ALTER TABLE customer_deceased_status_requests
    ADD COLUMN account_number VARCHAR(50);
