# Building the order history service

You write one broker function, one parser, four store methods and one consumer function. Each step has its own test file. Finish one step before starting the next, except that steps 1 and 2 can be done in either order.

Run one step:

```
uv run python -m pytest tests/test_1_broker.py
```

Add `-x` to stop at the first failure.

## When to start

Write the Java state machine first. These steps assume that you know its rules.

After that, you can do steps 1 to 6 before the Java service, PostgreSQL or Kafka exist. The tests supply everything they need.

## Steps

1. **Fictional broker (`fictional_broker/delivery.py`).** Think of each event as having an arrival time. What happens to the order if you add a small random delay to each one? Read about `random.Random` and why it differs from `random.seed`.

   When it passes, run `uv run python -m fictional_broker --seed 7` a few times, then change the seed.

2. **Reading a change (`order_history/change.py`).** Every failure must become `UnreadableChange`. List what `json.loads` and a missing key can raise. Two surprises to look for: `isinstance(True, int)` is `True` in Python, and `datetime.fromisoformat` accepts a time with no offset.

3. **Saving and history (`order_history/store.py`).** Read `database.py` first to see the two tables. Write `save` for the history table only, then `history`.
   - The table's key is the order ID plus the sequence. What does that do to a repeated change?
   - DynamoDB has no date type, and returns numbers as `Decimal`. Put each conversion in one place.
   - One answer holds at most 1 MB. Look up `LastEvaluatedKey`.

4. **Searching (`order_history/store.py`).** Extend `save` to update the latest table, then write the two searches.
   - Look up `ConditionExpression`. What must be true for a change to replace the latest state? What about an order's first change?
   - A refused condition arrives as an exception. Here, a refusal is normal. Every other error is not.
   - An item without the `reconcile` attribute stays out of the `to-reconcile` index.
   - If the service dies between the two writes, what fixes it?

5. **Reading from Kafka (`order_history/consumer.py`).** This is short. The order of the calls is the whole design. Decide which line may raise `UnreadableChange`, and keep the `try` around only that line.

6. **Web API (`order_history/api.py`).** Already written. Its tests pass once steps 3 and 4 do. Read it, then try it with the real parts described in the [README](README.md#try-it-with-real-parts).

7. **AWS (`aws/template.yaml`).** Optional. Follow [the AWS guide](aws/guide.md). The tests in this step only read the file.

## Check it against real parts

The tests use a stand-in for DynamoDB. Start the containers and run them again with the real one. This empties the local tables.

```powershell
docker compose -f ../compose.yaml up -d
$env:TEST_REAL_DYNAMODB = "1"
uv run python -m pytest
Remove-Item Env:TEST_REAL_DYNAMODB
```

On macOS or Linux, use `TEST_REAL_DYNAMODB=1 uv run python -m pytest`.

To see step 5 work, run `uv run --extra local python -m order_history consume` in one terminal. In another, send it a change:

```powershell
Get-Content sample-changes.jsonl | docker compose -f ../compose.yaml exec -T kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic order-changes
```

On macOS or Linux, replace `Get-Content` with `cat`. Stop the consumer halfway, start it again, and check that nothing is missing.

## When every test passes

- Refactor, then run the tests again.
- Answer one question under "Not decided yet" in the contract, and add a decision record.
- Update the status lines in this folder's README and in the main one.

## Can you explain it?

An interviewer may ask:

- PostgreSQL already holds the history. Why keep a second copy, and what does it cost you?
- Why DynamoDB here and PostgreSQL there?
- What happens if the consumer commits before it saves?
- Why is `sequence` a safer way to order changes than a timestamp?
- How would you add a search for "orders cancelled last week"?
- A search says `ACCEPTED`, but the order service says `FILLED`. Is that a bug?
