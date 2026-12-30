# Building the state machine

You write two methods in `OrderStateMachine`. The test file has six groups that match the steps below. Finish one group before starting the next.

Run one group:

```powershell
.\mvnw.cmd test "-Dtest=OrderStateMachineTest`$NormalPath"
```

On macOS or Linux, use `./mvnw test '-Dtest=OrderStateMachineTest$NormalPath'`.

## Steps

1. **Normal path (`NormalPath`).** Handle acknowledgement, rejection and fills. Try a `switch` over the sealed event type and leave out `default`. The compiler then tells you when a case is missing.
2. **Duplicates (`Duplicates`).** Where should this check live so that no event type can skip it?
3. **Out of order (`OutOfOrder`).** Look at what your acknowledgement code assumes about the current status.
4. **Cancel races (`CancelRaces`).** Work out a fill's new status in one place. It depends on the total filled and on the status before the fill.
5. **Unknown and conflict (`UnknownAndConflict`).** Decide which statuses mean the broker has replied.
6. **Next action (`NextAction`).** Order matters: check for reconciliation first.

## When every test passes

- Refactor, then run the tests again.
- Answer one question under "Not decided yet" in the contract.
- Add a decision record for it, using `docs/decisions/0001-no-automatic-resubmit.md` as the pattern.
- Update the status line in the README.

## Can you explain it?

An interviewer may ask:

- Why return an outcome instead of throwing an exception?
- Why is `UNKNOWN` different from `REJECTED`?
- What breaks if two threads apply events to the same order at once?
- How would this change if fills carried a running total instead of a quantity?
- Kafka can deliver a message more than once. Which part of this design makes that safe?
