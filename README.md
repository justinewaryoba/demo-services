# Bancassurance Customers Service


<!-- bancassurance-env-workflow -->

## Development Environment

Two modes, documented in the meta repo: `docs/local-development.md` (local-first, recommended for day-to-day work) and `docs/docker-development.md` (Docker-first).

Start shared infra first, commenting out anything you do not need in that file. The five `redis*` containers are unused by local runs:

```bash
docker compose -f ../../infra-services/compose.yml up -d
```

Host-local run. No `.env` is needed: the `default` profile is already host-local. Do not copy `.env.example` for a host run, and if a Docker-first `.env` is still present from container work, remove it or comment out its hostname lines — otherwise the process is pointed at `db` and `kafka`.

```bash
./mvnw clean package -DskipTests
./mvnw spring-boot:run
```

Docker run. `compose.yml` uses the registry image, which needs pull access to the private registry (`doctl registry login`); add `compose.override.yml` to run a local build instead, which needs no registry access. Copy `.env.example` to `.env` first and set `SERVICE_AUTH_TOKEN`.

```bash
./mvnw clean package -DskipTests
docker compose -f compose.yml -f compose.override.yml up -d --build
```

## Overview

The Bancassurance Customers Service is a backend application designed to manage customer-related operations for a bancassurance system. It is built using Spring Boot and follows a modular architecture.

## Features

- Customer management
- Address and contact information handling
- Partner and insurer management
- Location-based services
- Account management

## Insurer Portal Data Scope

When `/api/v1/insurers` is called with an insurer-portal token, the response is scoped to the
authenticated user's `insurerId`. Back-office and internal callers without an insurer id keep the
existing full insurer listing behavior.

Permission details received from auth-service and returned with insurer contact/account data use
`value` for the machine-readable authorization code and `name` for the human-readable label. The
retired `genericName` field is not part of this internal contract.

## NMB Customer Find-or-Create

`POST /api/v1/customers/nmb` returns the customer that exists after the request is processed,
whether the customer was newly created or found by existing account, phone, or identity data.
The response includes `primaryPhone` from the persisted customer primary phone record when one
exists; callers should treat that value as the current customer phone truth.

`POST /api/v1/customers/nmb/batch` applies the same find-or-create rules to an ordered `customers`
array and returns one item per input with its original `index`, `statusCode`, `message`, and optional
`customer`. Each item also includes `created`, which is `true` only when that pipeline run created
the customer. Internal pipeline callers include an optional `pipelineRunId`; Customers stores that
creation origin so retries return the same outcome after a worker restart. The maximum accepted size
is configured by `NMB_CUSTOMER_BATCH_MAX_SIZE` (default
`200`). Exact duplicate account numbers inside a request are reconciled once and fanned back out in
input order. Legacy account numbers linked to multiple customers select the owner identified by both
phone and identification when possible, otherwise the lowest customer ID, until the duplicate
ownership is cleaned up. Malformed input still fails request validation normally.

Both NMB endpoints use the same lock-and-lookup repository operation. The batch endpoint locks the
full request, performs the initial database lookup in bulk, then tracks matches created within the
same request without forcing a flush per row. Requests sharing an account, phone, or identity wait
for the current transaction, preventing concurrent duplicate creation. Both statements are static SQL
that pass the lookup keys as PostgreSQL arrays expanded with `unnest`, so a batch uses a fixed number
of bind parameters regardless of its size. Migration
`V14__add_customer_lookup_indexes.sql` indexes the account lookup and latest-primary-phone lookup;
phone and customer identification values already have unique indexes.

## Group-Life Onboarding

`POST /api/v1/customers/group-life/onboarding` is the internal customer-side
boundary for group-life quotation channels. In one transaction it reuses or
creates the named group, reconciles every submitted person through the existing
phone and government-identification rules, establishes their group memberships
and roles, and returns each authoritative customer ID against the caller's
request reference.

An existing group is reused only when it is active and eligible for cover.
Inactive, blacklisted, and pending-restriction groups are rejected before any
customer or membership changes are made.

This endpoint does not create a quotation. Sales Service remains responsible
for cross-service quotation orchestration. Existing group and member endpoints
retain their current request and response contracts.

## Branch Batch Creation

`GET /api/v1/branches` returns the paginated branch list in case-insensitive alphabetical order by
branch name. Branches with the same name use their database ID as a stable secondary order.

`POST /api/v1/branches/batch` accepts up to 1,000 non-null `{code, name}` entries for internal branch
synchronization. It trims values before validating their lengths, normalizes branch codes, collapses
identical duplicate entries, creates only codes that do not already exist, and returns
`createdCodes` plus `existingCodes`. Existing branches are never updated by this endpoint, so
manually corrected names and other branch details are
preserved. New batch-created branches intentionally leave region, district, coordinates, TIRA code,
and managerial email details unset until they are maintained through the normal branch-management
flow. The endpoint requires `MANAGE_BRANCHES`.

## Technologies Used

- **Java**: Programming language
- **Spring Boot**: Framework for building backend services
- **Jakarta Persistence (JPA)**: For database interactions
- **Docker**: Containerization
- **Maven**: Build tool

## Project Structure

```
├── src
│   ├── main
│   │   ├── java
│   │   │   └── com.nmb.bancassurance.customers
│   │   │       ├── annotations
│   │   │       ├── components
│   │   │       ├── config
│   │   │       ├── controllers
│   │   │       ├── dtos
│   │   │       ├── enumeration
│   │   │       ├── exceptions
│   │   │       ├── models
│   │   │       ├── repository
│   │   │       ├── seeder
│   │   │       ├── services
│   │   │       ├── utils
│   │   │       └── validation
│   │   └── resources
│   │       ├── application.properties
│   │       ├── banner.txt
│   │       └── keys
│   └── test
│       ├── java
│       │   └── com.nmb.bancassurance.customers
│       │       ├── services
│       │       └── BancassuranceCustomersServiceApplicationTests.java
│       └── resources
├── libs
├── target
├── Dockerfile
├── compose.yml
├── pom.xml
└── README.md
```

## Getting Started

### Prerequisites

- Java 21 or higher
- Maven
- Docker (optional for containerization)

Before building or running locally, install the bundled internal JARs:

```bash
./install-libs.sh
```

### Running the Application

1. Clone the repository:
   ```bash
   git clone <repository-url>
   ```
2. Navigate to the project directory:
   ```bash
   cd bancassurance-customers-service
   ```
3. Build the project:
   ```bash
   ./install-libs.sh
   ./mvnw clean install
   ```
4. Run the application:
   ```bash
   ./mvnw spring-boot:run
   ```


## Configuration

The application uses environment variables for configuration. Key properties include:

- `SERVER_PORT`: Port number for the application
- `SPRING_PROFILES_ACTIVE`: Optional Spring profile override. Leave unset for Docker and host-local default-profile development.
- `SERVER_CONTEXT_PATH`: Base context path for the application
- `CUSTOMER_LIST_TRANSACTION_TIMEOUT_SECONDS`: Maximum transaction duration for `GET /api/v1/customers`; defaults to `30` seconds. The endpoint runs in a read-only transaction and PostgreSQL work that exceeds this limit is cancelled so it cannot occupy a pooled connection indefinitely.

Customer-list requests log status, type, added-period, page, size, and whether a search value was supplied. Search values are deliberately excluded from this diagnostic log.
PostgreSQL sessions identify themselves as `bancassurance-customers-service` through the JDBC `ApplicationName`, allowing database operators to distinguish this service's sessions from other applications that share the database user.

Pending/incomplete customer lists use slice-based pagination so they do not execute an exact database
count. The existing `totalElements` and `totalPages` response keys remain available as progressive lower
bounds: while another page exists, they expose the current result range plus one additional record/page;
on the final page they become exact. Searched and unsearched pending lists use separate repository queries
so an ordinary page load does not evaluate account, phone, email, or customer-text search predicates.

## Seed Reference Data

Startup seeders load insurer accounts from `src/main/resources/data/insurers.json` and NMB reference accounts from `src/main/resources/data/nmb_accounts.json`. These files include the CBS14 account numbers consumed by products-service product-class account mappings, including Faraja premium collection account `211010029` and SANLAM premium deposit account `22306600331`.

## Database Migrations

Flyway migrations live in `src/main/resources/db/migration` and run against the schema configured by `DATABASE_SCHEMA`, which defaults to `customersdb`. Release migrations preserve legacy group account values by moving them into `customer_accounts`, derive `has_complete_kyc` from existing customer status before enforcing a default, and keep an audit table for any group names normalized before the unique-name constraint is applied. Migration `V16__optimize_incomplete_customer_list.sql` remains the production-applied partial-index migration; its version and checksum must not be reused. `V17__customer_deceased_status.sql` adds deceased-customer tracking and zone data, and `V18__blacklist_request_revision.sql` adds the dependent blacklist revision structures.

## License

This project is licensed under the MIT License. See the LICENSE file for details.

## Contact

For inquiries or support, contact [support@nmb.com](mailto:support@nmb.com).
