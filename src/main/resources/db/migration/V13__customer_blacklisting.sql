CREATE SEQUENCE IF NOT EXISTS customer_blacklist_requests_seq START WITH 1 INCREMENT BY 50;
CREATE TABLE customer_blacklist_requests
(
    id            BIGINT                      NOT NULL,
    created_at    TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at    TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at    TIMESTAMP WITHOUT TIME ZONE,
    customer_id   BIGINT                      NOT NULL,
    customer_type VARCHAR(20)                 NOT NULL,
    request_type  VARCHAR(10)                 NOT NULL,
    status        VARCHAR(20)                 NOT NULL,
    reason        VARCHAR(40)                 NOT NULL,
    narration     VARCHAR(255),
    remarks       VARCHAR(255),
    file_id       BIGINT,
    file_url      VARCHAR(1000),
    created_by    VARCHAR(50)                 NOT NULL,
    reviewed_by   VARCHAR(50),
    CONSTRAINT pk_customer_blacklist_requests PRIMARY KEY (id)
);

-- Latest-request lookup per customer; this is what resolves cover eligibility.
CREATE INDEX idx_customer_blacklist_requests_customer
    ON customer_blacklist_requests (customer_id, customer_type, id DESC);

CREATE INDEX idx_customer_blacklist_requests_type_status_id
    ON customer_blacklist_requests (request_type, status, id DESC)
    WHERE deleted_at IS NULL;

-- At most one in-flight (pending) request per customer.
CREATE UNIQUE INDEX idx_customer_blacklist_requests_single_pending
    ON customer_blacklist_requests (customer_id, customer_type)
    WHERE status = 'PENDING' AND deleted_at IS NULL;
