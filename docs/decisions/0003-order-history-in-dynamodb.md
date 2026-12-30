# 3. Order history in a separate Python service with DynamoDB

**Status:** accepted, not built yet

## Context

The order service answers questions about one order at a time. People also ask questions across orders, such as "which orders need reconciliation?" Those searches should not compete with saving fills.

This project also exists to practice Python, a NoSQL database and AWS.

## Decision

- Write a Python service that keeps its own copy of every order change. It lives in this repository, under `python`.
- Feed it from an `order-changes` topic that the Java service writes after it handles an event. It never reads the broker's raw events.
- Store the copy in DynamoDB: one table for every change, and one for each order's latest state.
- The copy is for searching only. The order service stays the one place that decides an order's state.

The Java service writes each outgoing message to PostgreSQL in the same transaction as the event. A separate step then sends it to Kafka. This is called a transactional outbox. Without it, a crash could save an event and never report it.

## Alternatives

- **Search PostgreSQL directly.** Less to run, and the right choice for a system this small. It would not give the searches their own copy, or practice in Python and NoSQL.
- **Read the broker's raw events.** No change to the Java service, but the state machine's rules would have to exist twice.
- **MongoDB.** More flexible searches, but it would show less about AWS.
- **A free-text search engine.** Nothing here needs one.

## Consequences

- Searches can be slightly behind the order service.
- The two services must agree on the message format in `python/contract.md`.
- A new kind of search may need a new index.
- Saving takes two writes. They are not one transaction, so saving again must repair a half-finished save.
- DynamoDB Local differs from the real service in limits and error details, so passing locally is not proof that it works on AWS.
