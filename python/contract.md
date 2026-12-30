# Contract

## Fictional broker

`deliver` takes events in their proper order and returns them the way a bad network might.

1. **Nothing is lost or invented.** Every event arrives at least once.
2. **A repeat is an exact copy**, with the same event ID.
3. **The same seed gives the same delivery**, so a failure can be reproduced.
4. **`repeat_chance` is per event.** 0 means no repeats. 1 means that every event repeats.
5. **`max_overtakes` limits lateness.** Without repeats, at most that many later events arrive before any one event. 0 keeps the original order.
6. **It changes nothing else.** The input list and Python's shared random numbers stay as they were.

## An order change

The Java order service sends one message to the `order-changes` topic each time it handles an event. It also sends one when an order is submitted.

```json
{
  "orderId": "order-006",
  "sequence": 3,
  "eventId": "order-006-e3",
  "eventType": "REJECTED",
  "outcome": "CONFLICT",
  "status": "PARTIALLY_FILLED",
  "quantity": 20,
  "filledQuantity": 10,
  "needsReconciliation": true,
  "changedAt": "2026-01-05T15:12:33Z"
}
```

| Field | Rule |
| --- | --- |
| `orderId`, `eventType`, `outcome`, `status` | Text that is not empty |
| `sequence` | Whole number, 0 or more. 0 is the submission. It then goes up by one with each event |
| `eventId` | Text that is not empty, or `null` for the submission |
| `quantity` | Whole number, 1 or more |
| `filledQuantity` | Whole number from 0 to `quantity`. This is the total so far |
| `needsReconciliation` | `true` or `false` |
| `changedAt` | ISO 8601 time that includes its offset from UTC |

`status`, `filledQuantity` and `needsReconciliation` describe the order after the event. Duplicates are not sent, because they change nothing.

Every field must be present. A message that breaks a rule is unreadable. Ignore fields that are not listed, so that the Java service can add one without breaking this one.

## Saving

1. **The history service never decides an order's state.** It records what the order service says.
2. **Saving the same change again changes nothing.**
3. **Changes can arrive in any order.** `sequence` says which is newer. Arrival time and `changedAt` do not.
4. **An older change never replaces the latest state.** It still joins the history.
5. **A save that stops halfway is repaired by saving again.**

## Searching

| Search | Result |
| --- | --- |
| One order's history | Every change, lowest sequence first |
| Orders with a status | Orders that have that status now, most recently changed first |
| Orders to reconcile | Orders that need reconciliation, most recently changed first |

There is no free-text search. DynamoDB finds items by key, so each search needs a key designed for it.

A search can be slightly behind the order service. Never use it to decide whether an action is safe. Ask the order service.

## Reading from Kafka

1. **Save first, then commit.** A crash in between causes a repeat, and saving handles repeats.
2. **When a save fails, do not commit.** Let the error stop the consumer. The message is read again after a restart.
3. **Set an unreadable message aside, then commit.** Otherwise it blocks every message behind it.

## Not decided yet

The tests do not cover these. Choose an answer, add a test, then record the decision.

- The same order and sequence arrive twice with different contents.
- A sequence number never arrives, so the history has a gap.
- Should a brief database failure be retried before the consumer stops?
