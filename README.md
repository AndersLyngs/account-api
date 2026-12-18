# account-api

API for a bank account that allows users to create an account, list their accounts and transfer funds between accounts.

Built with Java 21, [Quarkus](https://quarkus.io/) and Maven.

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

The API then runs on http://localhost:8080 (see [API](#api) below for what to call). Stop the app with `q` or `Ctrl+C`.

## API

| Method | Path | Description |
|---|---|---|
| `POST` | `/accounts` | Create an account. Returns `201 Created` with the account and a `Location` header. |
| `GET` | `/accounts` | List all accounts. |
| `GET` | `/accounts/{id}` | Get one account. |
| `GET` | `/accounts/{id}/transfers` | List every transfer into or out of an account, newest first. |
| `POST` | `/transfers` | Move an amount from one account to another. Returns `201 Created` with the recorded transfer and a `Location` header. |
| `GET` | `/transfers/{id}` | Get one transfer. |

Accounts are stored in an H2 database (see [Persistence](#persistence)), so they survive a restart.

Create an account (`owner` and `name` are required; `initialBalance` is optional and defaults to 0):

```bash
curl -i -X POST http://localhost:8080/accounts \
  -H "Content-Type: application/json" \
  -d '{"owner": "alice", "name": "Savings", "initialBalance": 100.50}'
```

List accounts:

```bash
curl http://localhost:8080/accounts
```

Transfer money between two accounts, using ids from the list:

```bash
curl -i -X POST http://localhost:8080/transfers \
  -H "Content-Type: application/json" \
  -d '{"fromAccountId": "<id>", "toAccountId": "<id>", "amount": 25.00}'
```

Amounts must be positive with at most two decimals. A transfer either changes both balances or neither.

See an account's history:

```bash
curl http://localhost:8080/accounts/<id>/transfers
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
| `404 Not Found` | An account or transfer in the path, or an account in the transfer request, doesn't exist. |
| `409 Conflict` | The source account has insufficient funds for the transfer. |

## Persistence

Accounts are stored with JPA (Hibernate ORM) in an [H2](https://h2database.com/) database:

- **Running the app:** a file database in `./data/`, created on first start, so accounts survive a restart. Delete the folder to start over. It is ignored by git.
- **Tests:** a fresh in-memory database for each run.

H2 runs inside the app, so there is nothing to install. Moving to a server database such as PostgreSQL only means changing the driver dependency and the `quarkus.datasource.*` settings in `application.properties`.

### Concurrent transfers

A transfer runs in one database transaction, so either both balances change or neither does. Before changing them, it locks both account rows (`SELECT ... FOR UPDATE`), so two transfers from the same account cannot both read the old balance and overdraw it. The rows are always locked in the same order (by account id), so two opposite transfers between the same accounts cannot deadlock. `TransferConcurrencyTest` runs 20 transfers at once to check both.

## Auditing

Every successful transfer is stored as a transfer record: id, source and target account, amount, and a UTC timestamp. The record is written in the same database transaction as the balance changes, so a transfer is recorded if and only if it happened; failed transfers leave no trace.

The history is append-only. The code has no way to change or delete a transfer record (no update or delete methods, and the columns are mapped as not updatable), so it cannot be rewritten through the application.

Not covered yet: an account's initial balance is set at creation and is not a transfer record, so the balance cannot be fully rebuilt from the history alone. A real bank would record the opening deposit as an entry too, and would also protect the history at the database level (for example by not granting `UPDATE`/`DELETE` on the table to the application's database user).

## Running the tests

```bash
./mvnw test
```

## Building and running the jar

```bash
./mvnw package
java -jar target/quarkus-app/quarkus-run.jar
```

## Troubleshooting

If `./mvnw` says `JAVA_HOME` is not set, point it at your JDK for the current session, for example:

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot"
```
