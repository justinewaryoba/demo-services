CREATE SEQUENCE IF NOT EXISTS branch_emails_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE branch_emails
(
    id         BIGINT                      NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_at TIMESTAMP WITHOUT TIME ZONE,
    email      VARCHAR(100)                NOT NULL,
    branch_id  BIGINT                      NOT NULL,
    CONSTRAINT pk_branch_emails PRIMARY KEY (id)
);