"""Where the data lives: the connection and the two tables. This file is complete."""

import os

import boto3

HISTORY_TABLE = "order-history"
LATEST_TABLE = "order-latest"
BY_STATUS = "by-status"
TO_RECONCILE = "to-reconcile"

LOCAL_ENDPOINT = "http://localhost:8000"


def _key(partition: str, sort: str | None = None) -> list[dict]:
    keys = [{"AttributeName": partition, "KeyType": "HASH"}]
    return keys + ([{"AttributeName": sort, "KeyType": "RANGE"}] if sort else [])


def _text(*names: str) -> list[dict]:
    return [{"AttributeName": name, "AttributeType": "S"} for name in names]


TABLES = [
    {
        # Every change to every order. One item per order and sequence.
        "TableName": HISTORY_TABLE,
        "KeySchema": _key("order_id", "sequence"),
        "AttributeDefinitions": [*_text("order_id"), {"AttributeName": "sequence", "AttributeType": "N"}],
    },
    {
        # The newest change to each order. One item per order.
        "TableName": LATEST_TABLE,
        "KeySchema": _key("order_id"),
        "AttributeDefinitions": _text("order_id", "status", "reconcile", "changed_at"),
        "GlobalSecondaryIndexes": [
            {
                "IndexName": BY_STATUS,
                "KeySchema": _key("status", "changed_at"),
                "Projection": {"ProjectionType": "ALL"},
            },
            {
                # An item without a "reconcile" attribute does not appear in this index at all.
                "IndexName": TO_RECONCILE,
                "KeySchema": _key("reconcile", "changed_at"),
                "Projection": {"ProjectionType": "ALL"},
            },
        ],
    },
]


def connect():
    """Uses DynamoDB on this computer unless ORDER_HISTORY_DATABASE is exactly "aws"."""
    if os.environ.get("ORDER_HISTORY_DATABASE") == "aws":
        return boto3.resource("dynamodb")
    return boto3.resource(
        "dynamodb",
        endpoint_url=LOCAL_ENDPOINT,
        region_name="us-east-1",
        aws_access_key_id="local",
        aws_secret_access_key="local",
    )


def create_tables(dynamodb) -> None:
    """Creates the tables that are missing. Local use only. On AWS, aws/template.yaml creates them."""
    existing = {table.name for table in dynamodb.tables.all()}
    for table in TABLES:
        if table["TableName"] not in existing:
            dynamodb.create_table(**table, BillingMode="PAY_PER_REQUEST").wait_until_exists()
