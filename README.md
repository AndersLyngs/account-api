# account-api

API for a bank account that allows users to create an account, list their accounts and transfer funds between accounts.

Built with Java 21, [Quarkus](https://quarkus.io/) and Maven.

## Technology choices

- **Java 21:** the current long-term support release. Records keep the request and response types short.
- **Quarkus:** gives a standard Jakarta EE stack (JAX-RS for REST, CDI, JPA, Bean Validation), so the code uses well-known APIs rather than framework-specific ones. It has ready-made extensions for what the challenge asks about (authentication, health checks, OpenAPI docs), starts fast, and has a dev mode with live reload. 
- **H2:** an embedded database, so a reviewer has nothing to install. It is still a real SQL database with transactions and row locks, so the locking that protects concurrent transfers is tested against a real database. Moving to PostgreSQL is a configuration change (see [Persistence](#persistence)).
- **`BigDecimal` for money:** exact decimal arithmetic. A `double` cannot represent amounts such as 0.10 exactly, so rounding errors would creep into balances.
- **Maven with the Maven wrapper:** a JDK is the only thing needed to build and run the project.

## Prerequisites

- JDK 21 or newer, with `JAVA_HOME` set
- A Bash shell: Git Bash on Windows, or any terminal on macOS/Linux

Maven does not need to be installed: the project includes the Maven wrapper (`./mvnw`), which downloads the right Maven version on first use.

All commands below are run from the project folder.

## Running the application

Start the app in dev mode, with live reload:

```bash
./mvnw quarkus:dev
```

The API then runs on http://localhost:8080 (see [API](#api) below for what to call). The easiest way to try it is Swagger UI at http://localhost:8080/q/swagger-ui: click **Authorize** and log in as one of the [demo users](#security). Stop the app with `q` or `Ctrl+C`.

## API

Every endpoint requires a logged-in user (HTTP Basic authentication), and users only see their own accounts. See [Security](#security) for the demo users.

| Method | Path | Description |
|---|---|---|
| `POST` | `/accounts` | Create an account for the logged-in user. Returns `201 Created` with the account and a `Location` header. |
| `GET` | `/accounts` | List the logged-in user's accounts. |
| `GET` | `/accounts/{id}` | Get one of your accounts. |
| `GET` | `/accounts/{id}/transfers` | List every transfer into or out of one of your accounts, newest first. |
| `POST` | `/transfers` | Move an amount from one of your accounts to any account. Returns `201 Created` with the recorded transfer and a `Location` header. |
| `GET` | `/transfers/{id}` | Get a transfer into or out of one of your accounts. |

Accounts are stored in an H2 database (see [Persistence](#persistence)), so they survive a restart.

Create an account as alice (`name` is required; `initialBalance` is optional and defaults to 0; the owner is always the logged-in user):

```bash
curl -i -u alice:alice-password -X POST http://localhost:8080/accounts \
  -H "Content-Type: application/json" \
  -d '{"name": "Savings", "initialBalance": 100.50}'
```

List alice's accounts:

```bash
curl -u alice:alice-password http://localhost:8080/accounts
```

Transfer money from one of alice's accounts to any account, for example one of bob's:

```bash
curl -i -u alice:alice-password -X POST http://localhost:8080/transfers \
  -H "Content-Type: application/json" \
  -d '{"fromAccountId": "<alice account id>", "toAccountId": "<any account id>", "amount": 25.00}'
```

Amounts must be positive with at most two decimals. A transfer either changes both balances or neither.

See an account's history:

```bash
curl -u alice:alice-password http://localhost:8080/accounts/<id>/transfers
```

### Errors

Every error has the same JSON body:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Request is invalid",
  "violations": [{"field": "amount", "message": "must be greater than 0"}]
}
```

`violations` is only present for invalid input.

| Status | When |
|---|---|
| `400 Bad Request` | Invalid input (missing fields, negative or zero amounts, more than two decimals, malformed JSON), or a transfer from an account to itself. |
| `401 Unauthorized` | Missing or wrong credentials. |
| `404 Not Found` | An account or transfer in the path, or an account in the transfer request, doesn't exist, or belongs to another user (see [Security](#security)). |
| `409 Conflict` | The source account has insufficient funds for the transfer. |

## Security

The API uses HTTP Basic authentication. Two demo users are defined in `application.properties`:

| User | Password |
|---|---|
| `alice` | `alice-password` |
| `bob` | `bob-password` |

- **Owner from the login:** an account's owner is the logged-in user. The request body has no owner field, so nobody can create an account for someone else.
- **Own accounts only:** users can only list, view and see the history of their own accounts, and can only transfer money *out of* their own accounts. They can transfer *into* any account, since paying someone else is the point of a transfer.
- **404, not 403:** another user's account or transfer gets the same `404 Not Found` as one that doesn't exist, so the endpoints for viewing accounts and transfers don't reveal which accounts exist. A transfer *to* an account does reveal whether it exists: a missing target gives `404`, while an existing one goes on to the balance check. That is unavoidable, since paying someone needs a real account. Account ids are random UUIDs, so they cannot be guessed.

Users are identified by their username; there is no user table. The checks live in the services, which get the current username as a parameter, so they are covered by plain unit tests.

This setup is for a demo. In production I would use an identity provider through OpenID Connect (for example Keycloak) instead of passwords in a config file, and serve the API over HTTPS only, since Basic authentication sends the password with every request.

## Persistence

Accounts are stored with JPA (Hibernate ORM) in an [H2](https://h2database.com/) database:

- **Running the app:** a file database in `./data/`, created on first start, so accounts survive a restart. Delete the folder to start over. It is ignored by git.
- **Tests:** a fresh in-memory database for each run.

H2 runs inside the app, so there is nothing to install. Moving to a server database such as PostgreSQL only means changing the driver dependency and the `quarkus.datasource.*` settings in `application.properties`.

### Concurrent transfers

A transfer runs in one database transaction, so either both balances change or neither does. It first checks that the user owns the source account, so a request against someone else's account fails before it locks anything. Before changing the balances, it locks both account rows (`SELECT ... FOR UPDATE`), so two transfers from the same account cannot both read the old balance and overdraw it. The rows are always locked in the same order (by account id), so two opposite transfers between the same accounts cannot deadlock. `TransferConcurrencyTest` runs 20 transfers at once to check both.

## Auditing

Every successful transfer is stored as a transfer record: id, source and target account, amount, and a UTC timestamp. The record is written in the same database transaction as the balance changes, so a transfer is recorded if and only if it happened; failed transfers leave no trace.

The history is append-only. The code has no way to change or delete a transfer record (no update or delete methods, and the columns are mapped as not updatable), so it cannot be rewritten through the application.

Not covered yet: an account's initial balance is set at creation and is not a transfer record, so the balance cannot be fully rebuilt from the history alone. A real bank would record the opening deposit as an entry too, and would also protect the history at the database level (for example by not granting `UPDATE`/`DELETE` on the table to the application's database user).

## Observability

| URL | What it shows |
|---|---|
| `/q/health` | Overall health: `UP` or `DOWN`, with each check. |
| `/q/health/live` | Liveness: the application is running. |
| `/q/health/ready` | Readiness: the application can serve requests, including a check that the database answers. |
| `/q/openapi` | The OpenAPI document describing the API. |
| `/q/swagger-ui` | Swagger UI, to read the docs and try the API in a browser. |

These need no login, so a load balancer or Kubernetes probes can use the health endpoints directly.

Every completed transfer is logged at `INFO` with its id, the user, the amount and both accounts. The log line is written after the transfer's transaction has committed, so the log never reports a transfer that was rolled back. Unexpected errors are logged at `ERROR` with the stack trace, while the client only gets a generic message.

Next steps for production: metrics (for example transfer counts and latencies with Micrometer and Prometheus), structured JSON logs, and request tracing with OpenTelemetry.

## Not included

The challenge lists a frontend and deployment as optional. I left both out to spend the time on the API itself: correct transfers under concurrency, security and auditing. Swagger UI (see [Observability](#observability)) gives a browser interface for trying the API.

## Running the tests

```bash
./mvnw test
```
