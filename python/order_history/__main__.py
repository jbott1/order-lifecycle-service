"""Commands for running the service on this computer. This file is complete.

python -m order_history load FILE   save changes from a file, one JSON message per line
python -m order_history consume     save changes from Kafka until you press Ctrl+C
python -m order_history serve       answer searches at http://localhost:8001/docs
"""

import os
import sys
from pathlib import Path

from order_history.change import parse_change
from order_history.database import connect, create_tables
from order_history.store import OrderHistoryStore


def open_store() -> OrderHistoryStore:
    dynamodb = connect()
    if os.environ.get("ORDER_HISTORY_DATABASE") != "aws":
        create_tables(dynamodb)
    return OrderHistoryStore(dynamodb)


def load(path: str) -> None:
    store = open_store()
    lines = [line for line in Path(path).read_bytes().splitlines() if line.strip()]
    for line in lines:
        store.save(parse_change(line))
    print(f"Saved {len(lines)} changes")


def consume() -> None:
    from order_history.consumer import handle_next
    from order_history.kafka import KafkaDeadLetters, KafkaSource

    store, source, dead_letters = open_store(), KafkaSource(), KafkaDeadLetters()
    print("Waiting for changes. Press Ctrl+C to stop.")
    try:
        while True:
            handle_next(source, store, dead_letters)
    except KeyboardInterrupt:
        print("Stopped")
    finally:
        source.close()


def serve() -> None:
    import uvicorn

    from order_history.api import create_app

    uvicorn.run(create_app(open_store()), port=8001)


match sys.argv[1:]:
    case ["load", path]:
        load(path)
    case ["consume"]:
        consume()
    case ["serve"]:
        serve()
    case _:
        sys.exit(__doc__)
