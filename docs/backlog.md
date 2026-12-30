# Backlog

What is left to build, in order. Finish a phase before starting the next, because each one depends on the one before. Phase 5 is the exception, and says which items can start early.

**Status:** planned. Only the contracts, tests and starter code exist today.

- **Owner:** *Repository owner* items hold the main design decisions, so the owner writes them. *Open* items can be done by anyone.
- **Size:** S, M or L compares items with each other. It is not a time estimate.
- **Free and local:** everything before phase 6 runs on one computer with free tools. Java tests run locally with `./mvnw verify` and `./mvnw -f service/pom.xml verify`, and Python tests with `uv run python -m pytest`. There is no hosted CI.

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

The first version worth demonstrating. Follow [its guide](../service/guide.md). The state machine stays free of Spring and SQL.

| ID | Item | Owner | Size | Done when |
| --- | --- | --- | --- | --- |
| 2.1 | Spring Boot application with a health endpoint. Done | Open | S | It starts with one documented command |
| 2.2 | PostgreSQL in Docker Compose. Done | Open | S | `docker compose up` gives any computer the same database |
| 2.3 | Schema and migrations: orders, plus an append-only event history. Done | Open | M | An empty database is built entirely by migrations |
| 2.4 | Move duplicate detection to a unique key on order ID and event ID, and decide how long to keep IDs | Repository owner | M | The database refuses a repeated event, and a decision record covers retention |
| 2.5 | Save the order and its event in one transaction, with a version check on the order | Repository owner | M | A test applies events from two threads and loses no fill |
| 2.6 | REST API: submit an order, post an event, read an order with its history and safe next action. Written, and works once 2.4 and 2.5 do | Open | M | OpenAPI documentation is generated and errors have one format |
| 2.7 | Integration tests against a real PostgreSQL using Testcontainers. Done | Open | M | They run in `./mvnw -f service/pom.xml verify` |
| 2.8 | Demo script: a duplicate, a late acknowledgement and a cancel race | Open | S | One command shows each case and the README explains the output |

## Phase 3: Kafka

Kafka redelivers messages, which is the problem the state machine is built to handle.

| ID | Item | Owner | Size | Done when |
| --- | --- | --- | --- | --- |
| 3.1 | Single-node Kafka in Docker Compose. Done, in `compose.yaml` | Open | S | It starts beside PostgreSQL |
| 3.2 | Decide the topic, event format and message key, using order ID as the starting point | Repository owner | S | A decision record explains what ordering the key does and does not guarantee |
| 3.3 | Consumer that commits its offset only after the database transaction | Repository owner | M | Stopping it mid-stream loses nothing and counts nothing twice |
| 3.4 | Send the fictional broker's events (5.1) to the topic, in the format chosen in 3.2 | Open | S | The same seed sends the same events |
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

## Phase 5: Order history in Python

A second service that makes orders searchable. Follow [its guide](../python/guide.md). The reasons are in [decision 3](decisions/0003-order-history-in-dynamodb.md).

Items 5.1 to 5.6 need only phase 1. Items 5.7 and 5.8 need phase 3.

| ID | Item | Owner | Size | Done when |
| --- | --- | --- | --- | --- |
| 5.1 | Fictional broker: repeat and reorder events | Repository owner | S | `test_1_broker.py` passes |
| 5.2 | Read an order change and refuse a bad one | Repository owner | S | `test_2_reading.py` passes |
| 5.3 | Save changes and list one order's history | Repository owner | M | `test_3_saving.py` passes |
| 5.4 | Search by status and by need for reconciliation | Repository owner | M | `test_4_searching.py` and `test_6_api.py` pass |
| 5.5 | Kafka consumer that saves before it commits | Repository owner | S | `test_5_consumer.py` passes |
| 5.6 | Run the tests against DynamoDB in Docker, then load and search the sample orders | Repository owner | S | The tests pass, and `order-006` is listed for reconciliation |
| 5.7 | Java: store each outgoing change in the same transaction as its event, then send it to `order-changes` | Repository owner | M | Stopping the service at any point loses no change |
| 5.8 | Demo of the whole path: broker, order service, history and search | Open | M | One command runs it, and killing the consumer midway changes nothing |

## Phase 6: AWS

Optional, after item 5.6. **It can cost money**, so read [the AWS guide](../python/aws/guide.md) and decide first.

| ID | Item | Owner | Size | Done when |
| --- | --- | --- | --- | --- |
| 6.1 | Give the search function the least access it needs, and make callers sign in | Repository owner | S | `test_7_aws.py` passes |
| 6.2 | Deploy, load the sample orders and search them | Repository owner | M | A signed request works and an unsigned one is refused |
| 6.3 | Record the demo, then delete everything | Repository owner | S | The recording is linked from the README and nothing is left running |

## Later, only if useful

- A reconciliation job that asks the fictional broker what it has.
- A page that shows an order's history.

## Not planned

- Real brokers, real orders or real market data.
- Splitting the order service into several services. The history service only reads what it reports.
- A service mesh, Helm charts or a hosted cluster.
- Hosted Kafka. It is billed for every hour it exists.
- AI search. The three searches do not need it, and a hosted model would cost money.
