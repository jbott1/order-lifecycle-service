# Order lifecycle service

Keeps an order's state correct when broker events arrive late, twice, out of order or not at all.

The service answers two questions about every order:

1. What state is it in?
2. What is safe to do next?

The second question matters most. If a broker never replies, sending the order again could buy twice. The service has no "resubmit" answer on purpose.

> **Status:** step 1 of 6. The contract and tests exist. The state machine is not written yet, so the tests fail.

The broker is fictional and all data is simulated. This project cannot place real orders and is not trading advice.

## Run the tests

You need Java 21. The Maven wrapper downloads the right Maven version.

```bash
./mvnw test          # macOS, Linux
.\mvnw.cmd test      # Windows
```

## Where things are

| Path | What it holds |
| --- | --- |
| [docs/contract.md](docs/contract.md) | The rules every implementation must follow |
| [docs/guide.md](docs/guide.md) | How to build the state machine, one test group at a time |
| [docs/backlog.md](docs/backlog.md) | What is left to build, in order |
| [service](service/README.md) | The web service and its PostgreSQL database, with their own guide |
| [python](python/README.md) | The fictional broker and the order history service, with their own guide |
| [docs/decisions](docs/decisions) | Why the design is the way it is |
| [CONTRIBUTING.md](CONTRIBUTING.md) | How to propose a change |

## Roadmap

1. **State machine:** plain Java, with a test for each failure case.
2. **Service:** Spring Boot, OpenAPI and PostgreSQL.
3. **Kafka:** events from a topic, with duplicate and replay tests.
4. **Kubernetes:** containers and a small local cluster.
5. **Order history:** a Python service that copies every order change to DynamoDB for searching.
6. **AWS:** the order history searches on AWS, for a short recorded demo.

The [backlog](docs/backlog.md) breaks each step into items and says when each is done.

## How AI was used

Claude drafted the contracts, tests and documents. In `service`, Claude also wrote the tables and the web API. In `python`, Claude also wrote the database tables, the web API, the Kafka connection and most of the AWS template. The state machine, the code that saves orders and the Python core logic are written by the repository owner. Update this section whenever that changes.
