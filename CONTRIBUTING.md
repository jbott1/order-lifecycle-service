# Contributing

## Before you start

1. Run `./mvnw test` and note the result.
2. Read [the contract](docs/contract.md). Tests and code both follow it.

## Making a change

- Change one behavior at a time.
- Changing a rule? Update the contract and its test first, then the code.
- Never weaken a test to make it pass. If a test is wrong, say why in the commit message.
- Record a decision in `docs/decisions` when you choose between real alternatives.
- Working in `service`? Run `./mvnw -f service/pom.xml test`, with Docker running.
- Working in `python`? Its [contract](python/contract.md) and tests follow the same rules. Run `uv run python -m pytest` there.
- Keep the state machine pure: no clock, database, network or logging.

## Before you commit

- All tests pass, apart from step 1 tests you have not reached yet.
- No real account, broker or employer information appears anywhere.
- Your commit email is GitHub's no-reply address. Check it with `git config user.email`.

## Commit messages

Say what changed and why, for example: `Record late fills after a cancel so filled quantity stays correct`.
