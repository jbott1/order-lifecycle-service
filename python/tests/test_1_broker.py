"""Step 1. The fictional broker: python -m pytest tests/test_1_broker.py"""

import random

import pytest

from fictional_broker.delivery import deliver
from fictional_broker.events import example_orders

EVENTS = example_orders(10)
SEEDS = range(20)


@pytest.mark.parametrize("seed", SEEDS)
def test_every_event_arrives_and_none_is_invented(seed):
    assert set(deliver(EVENTS, seed=seed)) == set(EVENTS)


def test_the_same_seed_gives_the_same_delivery():
    assert deliver(EVENTS, seed=7) == deliver(EVENTS, seed=7)


def test_different_seeds_give_different_deliveries():
    assert len({tuple(deliver(EVENTS, seed=seed)) for seed in SEEDS}) > 1


def test_no_repeats_when_the_chance_is_zero():
    assert len(deliver(EVENTS, seed=1, repeat_chance=0)) == len(EVENTS)


def test_every_event_repeats_when_the_chance_is_one():
    delivered = deliver(EVENTS, seed=1, repeat_chance=1)
    assert all(delivered.count(event) >= 2 for event in EVENTS)


def test_some_events_repeat_at_the_usual_chance():
    repeats = sum(len(deliver(EVENTS, seed=seed)) - len(EVENTS) for seed in SEEDS)
    assert 0 < repeats < len(EVENTS) * len(SEEDS)


def test_the_order_is_kept_when_nothing_may_overtake():
    assert deliver(EVENTS, seed=1, repeat_chance=0, max_overtakes=0) == EVENTS


@pytest.mark.parametrize("seed", SEEDS)
def test_an_event_is_overtaken_only_so_many_times(seed):
    delivered = deliver(EVENTS, seed=seed, repeat_chance=0, max_overtakes=2)
    for position, event in enumerate(EVENTS):
        arrived_first = delivered[: delivered.index(event)]
        assert len([late for late in EVENTS[position + 1 :] if late in arrived_first]) <= 2


def test_events_do_arrive_out_of_order():
    assert any(deliver(EVENTS, seed=seed, repeat_chance=0) != EVENTS for seed in SEEDS)


def test_the_original_list_is_not_changed():
    events = list(EVENTS)
    deliver(events, seed=1)
    assert events == EVENTS


def test_other_random_numbers_in_the_program_are_left_alone():
    random.seed(12345)
    before = random.getstate()
    deliver(EVENTS, seed=1)
    assert random.getstate() == before


def test_an_empty_list_delivers_nothing():
    assert deliver([], seed=1) == []
