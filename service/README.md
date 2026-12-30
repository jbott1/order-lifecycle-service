# The web service

A Spring Boot application around the state machine. It keeps orders and their history in PostgreSQL and answers over HTTP.

> **Status:** the tables, web API and tests exist. `OrderStore` is not written yet. It also needs the finished state machine.

This is a separate Maven project, so the state machine and its tests stay free of Spring. It compiles the state machine directly from `../src/main/java`.

## Run the tests

Docker must be running. The tests start their own PostgreSQL and remove it afterwards. From the repository's main folder:

```
.\mvnw.cmd -f service\pom.xml test    # Windows
./mvnw -f service/pom.xml test        # macOS, Linux
```

## Where things are

| Path in `src/main` | What it holds |
| --- | --- |
| `OrderStore.java` | **You write this.** Follow [the guide](guide.md) |
| `OrderController.java` | The HTTP API. Complete |
| `EventRow.java`, `HistoryEntry.java` | The shape of an event in the database. Complete |
| `V1__orders_and_events.sql` | The tables. Complete |

## Run the service

Do this after the tests pass. From the main folder:

```
docker compose up -d postgres
.\mvnw.cmd -f service\pom.xml spring-boot:run
```

Open <http://localhost:8080/swagger-ui.html> to try each request, or <http://localhost:8080/actuator/health> to check that it is running.
