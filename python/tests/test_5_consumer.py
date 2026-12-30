"""Step 5. Reading from Kafka: python -m pytest tests/test_5_consumer.py

Kafka is not needed. These tests record what your code does, and in which order.
"""

import json

import pytest
from test_2_reading import GOOD

from order_history.change import UnreadableChange
from order_history.consumer import handle_next


class FakeMessage:
    def __init__(self, value):
        self._value = value

    def value(self):
        return self._value


class Recorder:
    """Stands in for Kafka, the store and the dead-letter topic."""

    def __init__(self, *messages, broken=None):
        self.waiting = list(messages)
        self.broken = broken
        self.log = []

    def next(self):
        return self.waiting.pop(0) if self.waiting else None

    def _do(self, step):
        if step == self.broken:
            raise ConnectionError(f"{step} failed")
        self.log.append(step)

    def save(self, change):
        self._do("save")

    def send(self, message, reason):
        assert reason, "say why the message could not be read"
        self._do("dead letter")

    def commit(self, message):
        self._do("commit")


GOOD_MESSAGE = FakeMessage(json.dumps(GOOD).encode())
BAD_MESSAGE = FakeMessage(b"not json")


def run(recorder):
    return handle_next(recorder, recorder, recorder)


def test_nothing_happens_when_nothing_arrives():
    recorder = Recorder()
    assert run(recorder) is False
    assert recorder.log == []


def test_a_change_is_saved_before_it_is_committed():
    recorder = Recorder(GOOD_MESSAGE)
    assert run(recorder) is True
    assert recorder.log == ["save", "commit"]


def test_a_change_that_could_not_be_saved_is_not_committed():
    recorder = Recorder(GOOD_MESSAGE, broken="save")
    with pytest.raises(ConnectionError):
        run(recorder)
    assert recorder.log == []


def test_an_unreadable_message_is_set_aside_and_then_committed():
    recorder = Recorder(BAD_MESSAGE)
    assert run(recorder) is True
    assert recorder.log == ["dead letter", "commit"]


def test_an_unreadable_message_is_not_lost_when_it_cannot_be_set_aside():
    recorder = Recorder(BAD_MESSAGE, broken="dead letter")
    with pytest.raises(ConnectionError):
        run(recorder)
    assert recorder.log == []


def test_one_bad_message_does_not_block_the_next():
    recorder = Recorder(BAD_MESSAGE, GOOD_MESSAGE)
    run(recorder)
    run(recorder)
    assert recorder.log == ["dead letter", "commit", "save", "commit"]


def test_a_database_problem_is_never_treated_as_an_unreadable_message():
    recorder = Recorder(GOOD_MESSAGE)

    def reject(change):
        raise ValueError("the database refused it")

    recorder.save = reject
    with pytest.raises(ValueError) as problem:
        run(recorder)
    assert not isinstance(problem.value, UnreadableChange)
    assert recorder.log == []
