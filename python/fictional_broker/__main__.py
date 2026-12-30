"""Prints a messy delivery, one JSON event per line."""

import argparse
import json
from dataclasses import asdict

from fictional_broker.delivery import deliver
from fictional_broker.events import example_orders

parser = argparse.ArgumentParser(prog="python -m fictional_broker", description=__doc__)
parser.add_argument("--orders", type=int, default=3)
parser.add_argument("--seed", type=int, default=1, help="the same seed always prints the same delivery")
arguments = parser.parse_args()

for event in deliver(example_orders(arguments.orders), seed=arguments.seed):
    print(json.dumps(asdict(event)))
