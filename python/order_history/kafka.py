"""Connects the consumer to a real Kafka. This file is complete."""

from confluent_kafka import Consumer, KafkaException, Message, Producer

SERVER = "localhost:9092"
TOPIC = "order-changes"
DEAD_LETTER_TOPIC = "order-changes-unreadable"


class KafkaSource:
    def __init__(self):
        self._consumer = Consumer(
            {
                "bootstrap.servers": SERVER,
                "group.id": "order-history",
                "enable.auto.commit": False,
                "auto.offset.reset": "earliest",
                "allow.auto.create.topics": True,
            }
        )
        self._consumer.subscribe([TOPIC])

    def next(self) -> Message | None:
        message = self._consumer.poll(1.0)
        if message is not None and message.error():
            if message.error().retriable() or message.error().name() == "UNKNOWN_TOPIC_OR_PART":
                return None
            raise KafkaException(message.error())
        return message

    def commit(self, message: Message) -> None:
        self._consumer.commit(message=message, asynchronous=False)

    def close(self) -> None:
        self._consumer.close()


class KafkaDeadLetters:
    def __init__(self):
        self._producer = Producer({"bootstrap.servers": SERVER})

    def send(self, message: Message, reason: str) -> None:
        failures = []
        self._producer.produce(
            DEAD_LETTER_TOPIC,
            key=message.key(),
            value=message.value(),
            headers={"reason": reason},
            on_delivery=lambda error, _: failures.append(error) if error else None,
        )
        if self._producer.flush(10) or failures:
            raise RuntimeError(f"could not store the unreadable message: {failures or 'timed out'}")
