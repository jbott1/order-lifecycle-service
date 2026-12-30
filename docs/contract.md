# Order state contract

An order starts as `PENDING_SUBMIT` with nothing filled. Each event produces a new order and one outcome.

## Outcomes

| Outcome | Meaning |
| --- | --- |
| `APPLIED` | Status or filled quantity changed |
| `DUPLICATE` | This event ID was already handled. The order is returned unchanged |
| `STALE` | A valid event that arrived too late to matter |
| `CONFLICT` | The event contradicts what we know |

Check for a duplicate before anything else. Remember the ID of every other event, including stale and conflicting ones.

## Rules

1. **Duplicates change nothing.** Two different event IDs with the same quantity are two fills.
2. **Fills are facts.** Record a fill even if no acknowledgement has arrived, or the order was already cancelled.
3. **Filled quantity never exceeds ordered quantity.** A fill that would exceed it is a `CONFLICT` and none of it is counted.
4. **Orders never move backwards.** A late acknowledgement does not turn `PARTIALLY_FILLED` into `ACCEPTED`.
5. **A cancel is a request until the broker confirms it.** A partial fill keeps the order `CANCEL_PENDING`. A complete fill makes it `FILLED`.
6. **A cancelled order keeps its fills.** A late partial fill leaves it `CANCELLED`. A late fill that completes it makes it `FILLED`.
7. **Silence means `UNKNOWN`, not failed.** A later reply resolves it. A timeout after any reply is `STALE`.
8. **A rejection after a fill is a `CONFLICT`.**
9. **A conflict sets `needsReconciliation`.** No later event clears it.

## What is safe next

| Order | Action |
| --- | --- |
| `needsReconciliation` is true, or status is `UNKNOWN` | `RECONCILE` |
| `FILLED`, `CANCELLED` or `REJECTED` | `NONE` |
| Anything else | `WAIT` |

Reconciliation comes first, even when the order looks finished.

## Not decided yet

The tests do not cover these. Choose an answer, add a test, then record the decision.

- A fill arrives after the order was `REJECTED`.
- We ask to cancel an `UNKNOWN` order.
- The same event ID arrives twice with different contents.
- The broker rejects the cancel request. There is no event for this yet.
- A set of every event ID grows forever. When is it safe to forget one?
