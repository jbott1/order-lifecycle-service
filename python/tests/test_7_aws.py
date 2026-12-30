"""Step 7. The AWS template. These only read the file. They never contact AWS and cost nothing."""

from pathlib import Path

import pytest
import yaml

from order_history.database import TABLES


class Loader(yaml.SafeLoader):
    """Reads !Ref, !Sub and !GetAtt as {"Ref": ...}, {"Sub": ...} and {"GetAtt": ...}."""


def _function(loader, name, node):
    if isinstance(node, yaml.ScalarNode):
        return {name: loader.construct_scalar(node)}
    return {name: loader.construct_sequence(node, deep=True)}


Loader.add_multi_constructor("!", _function)

TEMPLATE = Path(__file__).parents[1] / "aws" / "template.yaml"
RESOURCES = yaml.load(TEMPLATE.read_text(encoding="utf-8"), Loader)["Resources"]
FUNCTION = RESOURCES["SearchFunction"]["Properties"]
TABLE_PROPERTIES = [r["Properties"] for r in RESOURCES.values() if r["Type"] == "AWS::DynamoDB::Table"]


def as_list(value):
    return value if isinstance(value, list) else [value]


@pytest.fixture
def statements():
    policies = as_list(FUNCTION.get("Policies", []))
    found = [
        s for policy in policies if isinstance(policy, dict) for s in as_list(policy.get("Statement", []))
    ]
    assert found, "the function has no policy statement yet"
    assert len(found) == sum(len(as_list(policy["Statement"])) for policy in policies), "use statements only"
    return found


def test_the_function_may_only_search(statements):
    assert {action for s in statements for action in as_list(s["Action"])} == {"dynamodb:Query"}
    assert {s["Effect"] for s in statements} == {"Allow"}


def test_the_function_may_only_reach_these_two_tables_and_their_indexes(statements):
    resources = [resource for s in statements for resource in as_list(s["Resource"])]
    assert "*" not in resources
    text = str(resources)
    assert "HistoryTable.Arn" in text
    assert "LatestTable.Arn" in text
    assert "/index/" in text, "searches read the indexes, which have their own names"


def test_a_caller_must_be_signed_in_to_aws():
    assert FUNCTION.get("FunctionUrlConfig", {}).get("AuthType") == "AWS_IAM"


def test_capacity_stays_inside_the_free_allowance():
    parts = [part for table in TABLE_PROPERTIES for part in [table, *table.get("GlobalSecondaryIndexes", [])]]
    assert {table["BillingMode"] for table in TABLE_PROPERTIES} == {"PROVISIONED"}
    for unit in ("ReadCapacityUnits", "WriteCapacityUnits"):
        assert sum(part["ProvisionedThroughput"][unit] for part in parts) <= 25


def test_the_tables_match_the_local_ones():
    def shape(table):
        indexes = table.get("GlobalSecondaryIndexes", [])
        return {
            "name": table["TableName"],
            "key": table["KeySchema"],
            "attributes": sorted(
                a["AttributeName"] + a["AttributeType"] for a in table["AttributeDefinitions"]
            ),
            "indexes": {i["IndexName"]: (i["KeySchema"], i["Projection"]) for i in indexes},
        }

    assert [shape(table) for table in TABLE_PROPERTIES] == [shape(table) for table in TABLES]


def test_logs_are_deleted_after_a_while():
    assert RESOURCES["SearchLogs"]["Properties"]["RetentionInDays"] <= 30
