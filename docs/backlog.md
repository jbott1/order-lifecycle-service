# Backlog

What is left to build, in order. Finish a phase before starting the next, because each one depends on the one before.

**Status:** planned. Only the contract and tests exist today.

- **Owner:** *Repository owner* items hold the main design decisions, so the owner writes them. *Open* items can be done by anyone.
- **Size:** S, M or L compares items with each other. It is not a time estimate.
- **Free and local:** everything runs on one computer with free tools. Tests run locally with `./mvnw verify`. There is no hosted CI.

## Phase 1: State machine

Plain Java, no framework. Follow [the guide](guide.md).

| ID | Item | Owner | Size | Done when |
| --- | --- | --- | --- | --- |
| 1.1 | Normal path | Repository owner | S | The `NormalPath` tests pass |
| 1.2 | Duplicates | Repository owner | S | The `Duplicates` tests pass |
| 1.3 | Out-of-order events | Repository owner | S | The `OutOfOrder` tests pass |
| 1.4 | Cancel and fill races | Repository owner | M | The `CancelRaces` tests pass |
| 1.5 | Unknown and conflict | Repository owner | M | The `UnknownAndConflict` tests pass |
| 1.6 | Safe next action | Repository owner | S | All 33 tests pass |
| 1.7 | Decide the open questions in [the contract](contract.md#not-decided-yet), except when to forget event IDs (see 2.4) | Repository owner | M | Each answer has a test and a decision record |

## Phase 2: Service and database

The first version worth demonstrating. The state machine stays free of Spring and SQL.

| ID | Item | Owner | Size | Done when |
| --- | --- | --- | --- | --- |
| 2.1 | Spring Boot application with a health endpoint | Open | S | It starts with one documented command |
| 2.2 | PostgreSQL in Docker Compose | Open | S | `docker compose up` gives any computer the same database |
| 2.3 | Schema and migrations: orders, plus an append-only event history | Open | M | An empty database is built entirely by migrations |
| 2.4 | Move duplicate detection to a unique key on order ID and event ID, and decide how long to keep IDs | Repository owner | M | The database refuses a repeated event, and a decision record covers retention |
| 2.5 | Save the order and its event in one transaction, with a version check on the order | Repository owner | M | A test applies events from two threads and loses no fill |
| 2.6 | REST API: submit an order, post an event, read an order with its history and safe next action | Open | M | OpenAPI documentation is generated and errors have one format |
| 2.7 | Integration tests against a real PostgreSQL using Testcontainers | Open | M | They run in `./mvnw verify` |
| 2.8 | Demo script: a duplicate, a late acknowledgement and a cancel race | Open | S | One command shows each case and the README explains the output |

## Phase 3: Kafka

Kafka redelivers messages, which is the problem the state machine is built to handle.

| ID | Item | Owner | Size | Done when |
| --- | --- | --- | --- | --- |
| 3.1 | Add a single-node Kafka to Docker Compose | Open | S | It starts beside PostgreSQL |
| 3.2 | Decide the topic, event format and message key, using order ID as the starting point | Repository owner | S | A decision record explains what ordering the key does and does not guarantee |
| 3.3 | Consumer that commits its offset only after the database transaction | Repository owner | M | Stopping it mid-stream loses nothing and counts nothing twice |
| 3.4 | Fictional broker that sends late, repeated and reordered events | Open | M | A seed makes every run repeatable |
| 3.5 | Dead-letter topic for messages that cannot be read | Open | S | One bad message does not block the rest |
| 3.6 | Replay test: read the whole topic again from the start | Open | M | Every order ends in the same state as before |
| 3.7 | Metrics for events by outcome, consumer lag and orders needing reconciliation | Open | S | They are visible from the running service |

## Phase 4: Kubernetes

Kept small on purpose. One service does not need Kubernetes. It earns its place here because running several copies tests whether orders stay correct when a copy dies.

| ID | Item | Owner | Size | Done when |
| --- | --- | --- | --- | --- |
| 4.1 | Container image that runs as a non-root user | Open | S | The service runs from the image in Docker Compose |
| 4.2 | Local cluster with a Deployment, Service, configuration and secrets | Open | M | One command creates it and one removes it |
| 4.3 | Readiness and liveness checks, resource limits and graceful shutdown | Open | M | A rolling update drops no requests |
| 4.4 | Failure demo: kill a copy while events are flowing | Repository owner | M | Final state matches a run with no failure, and the result is written up |

PostgreSQL and Kafka stay in Docker Compose. Running them well inside a cluster is a separate problem that this project does not try to solve.

## Later, only if useful

- A short recorded demo on AWS. This can cost money, so it needs a decision first.
- A reconciliation job that asks the fictional broker what it has.
- A page that shows an order's history.

## Not planned

- Real brokers, real orders or real market data.
- Splitting the service into several services.
- A service mesh, Helm charts or a hosted cluster.
