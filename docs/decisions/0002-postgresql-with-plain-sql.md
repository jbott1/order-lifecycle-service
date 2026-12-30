# 2. PostgreSQL with plain SQL

**Status:** accepted, not built yet

## Context

Phase 2 stores each order and its event history. Saving an event must never lose a fill, even when two updates reach the same order at once. The service also has to run the same way on any computer, for free.

## Decision

- Use PostgreSQL 18 in Docker.
- Write the SQL by hand and run it through Spring's `JdbcClient`.
- Build the tables with Flyway migrations.

The state machine stays free of Spring and SQL.

## Alternatives

- **JPA with Hibernate.** Less code, but it hides the save sequence, which is the part this project exists to show.
- **SQL Server.** Capable, but it adds setup without solving a problem PostgreSQL leaves open.
- **PostgreSQL 19.** Newer, but the Flyway version that Spring Boot 4.2 provides only recognizes versions up to 18.

## Consequences

- We write and test the version check ourselves. Hibernate would have supplied one.
- Tests need a real PostgreSQL, so they need Docker.
- Revisit the version when Flyway recognizes PostgreSQL 19.
- How long to keep event IDs is a separate decision, made in backlog item 2.4.
