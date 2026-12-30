"""What AWS Lambda runs. This file is complete."""

from mangum import Mangum

from order_history.api import create_app
from order_history.database import connect
from order_history.store import OrderHistoryStore

handler = Mangum(create_app(OrderHistoryStore(connect())), lifespan="off")
