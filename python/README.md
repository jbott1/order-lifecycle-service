# Order history, in Python

This folder holds two small programs that work with the Java order service:

- **Fictional broker:** sends order events late, twice and out of order.
- **Order history:** saves every change to every order in DynamoDB, and makes the orders searchable.

> **Status:** the contract, tests, database tables and web API exist. The core logic is not written yet, so most tests fail.

All data is simulated. Nothing here contacts a real broker, and nothing contacts AWS unless you follow [the AWS guide](aws/guide.md).

## Run the tests

Install [uv](https://docs.astral.sh/uv/getting-started/installation/), which also downloads the right Python. Then, in this folder:

```
uv run python -m pytest
```

The commands are the same on Windows, macOS and Linux. You do not need Docker for the tests.

## Where things are

| Path | What it holds |
| --- | --- |
| [contract.md](contract.md) | The rules |
| [guide.md](guide.md) | How to build it, one test file at a time |
| [aws/guide.md](aws/guide.md) | How to run the searches on AWS, and what that can cost |
| `fictional_broker/delivery.py` | **You write this** |
| `order_history/change.py`, `store.py`, `consumer.py` | **You write these** |
| `aws/template.yaml` | **You write two parts of this** |
| Everything else in `order_history` | Complete |

## Try it with real parts

Do this after step 4 of the guide. It needs Docker. From this folder:

```
docker compose -f ../compose.yaml up -d
uv run --extra local python -m order_history load sample-changes.jsonl
uv run --extra local python -m order_history serve
```

Open <http://localhost:8001/docs> to search. The sample file holds seven orders, with some changes repeated and all of them shuffled. `order-006` needs reconciliation.

The local database forgets everything when its container stops.
