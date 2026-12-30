# Saving orders in PostgreSQL

You write four methods in `OrderStore`. `OrderStoreTest` has four groups that match the steps below. `SchemaTest` passes from the start.

**Finish the state machine first.** `record` calls it, so only group 1 can pass without it.

Run one group from the main folder. Docker must be running.

```powershell
.\mvnw.cmd -f service\pom.xml test "-Dtest=OrderStoreTest`$SubmitAndFind"
```

On macOS or Linux, use `./mvnw -f service/pom.xml test '-Dtest=OrderStoreTest$SubmitAndFind'`.

Read [the tables](src/main/resources/db/migration/V1__orders_and_events.sql) before you start. Spring's `JdbcClient` runs the SQL.

## Steps

1. **Submit and find (`SubmitAndFind`).** Insert an order, then read it back. How does the database tell you that the ID is taken? Why is that safer than looking first?
2. **Record an event (`RecordAnEvent`).** Read the order and its `version`. Give the order and the event to the state machine. Save what it returns, raise the version by one, and insert the event with that version as its `sequence`. `EventRow.of` gives you the event's columns. Then write `history`.
3. **Repeated events (`RepeatedEvents`).** The state machine looks for the event's ID in `seenEventIds`. You do not need to load every ID. Which one does it need to know about?
4. **Two updates at once (`TwoUpdatesAtOnce`).**
   - Put all of step 2 in one transaction with `transaction.execute`.
   - Add the version you read to the `WHERE` clause of the update. What does it mean when no row changes?
   - Then start again from the beginning, with a new read. Set a limit, and throw `OrderBusyException` when you reach it.
   - Two copies of one event can both pass the check in step 3. What stops the second one, and what should you do next?

`OrderApiTest` passes when all four groups do.

## See the problem for yourself

After step 4 passes, try this:

1. Remove the version check and run the group again. It still passes. Which rule in the table definitions saved you?
2. Remove that rule from the migration too. Now fills disappear, and the service reports no error.
3. Put both back. The check in your code finds the problem first, and the table rule is there if the code is ever wrong.

## When every test passes

- Decide how long to keep event IDs (backlog item 2.4), and add a decision record. Read [the contract](../docs/contract.md#not-decided-yet) first.
- Update the status lines in this folder's README and in the main one.

## Can you explain it?

An interviewer may ask:

- What is a lost update? Name the two things here that prevent it.
- When would you lock the row with `SELECT ... FOR UPDATE` instead?
- Why must the order and its event be saved in one transaction?
- The database refuses an impossible quantity, and so does the state machine. Why have both?
- Why return `503` when an order is too busy, and what should the caller do?
