# 1. Never resubmit automatically

**Status:** accepted

## Context

A broker may receive an order even when its reply is lost. From our side, that looks the same as the order never arriving.

## Decision

A missing reply makes the order `UNKNOWN`. The only safe action is `RECONCILE`: ask the broker what it has. `SafeAction` has no resubmit value, so calling code cannot be told to resend.

## Alternatives

- **Retry after a timeout.** Simple, but it can place the same order twice.
- **Retry with an idempotency key.** Safe only if the broker promises to honor the key. Our fictional broker makes no such promise.

## Consequences

- An order can stay `UNKNOWN` until someone or something reconciles it.
- The service needs a reconciliation step later.
- If a broker does support idempotency keys, revisit this decision.
