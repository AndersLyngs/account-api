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
| `GET` | `/accounts/{id}` | Get one account, or `404 Not Found` if it doesn't exist. |

Accounts are kept in memory for now, so they are gone when the app restarts.

Create an account (`initialBalance` is optional and defaults to 0):

```bash
curl -i -X POST http://localhost:8080/accounts \
  -H "Content-Type: application/json" \
  -d '{"owner": "alice", "name": "Savings", "initialBalance": 100.50}'
```

List accounts:

```bash
curl http://localhost:8080/accounts
```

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
