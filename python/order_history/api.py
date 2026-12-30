"""The searches over HTTP. This file is complete and works once the store does."""

from typing import Annotated

from fastapi import FastAPI, HTTPException, Query

from order_history.change import OrderChange
from order_history.store import OrderHistoryStore

Limit = Annotated[int, Query(ge=1, le=100)]


def create_app(store: OrderHistoryStore) -> FastAPI:
    app = FastAPI(title="Order history", description="Simulated orders only.")

    @app.get("/orders/{order_id}/history")
    def history(order_id: str) -> list[OrderChange]:
        changes = store.history(order_id)
        if not changes:
            raise HTTPException(404, "No history for this order")
        return changes

    @app.get("/orders")
    def with_status(status: str, limit: Limit = 20) -> list[OrderChange]:
        return store.with_status(status, limit)

    @app.get("/orders/to-reconcile")
    def to_reconcile(limit: Limit = 20) -> list[OrderChange]:
        return store.to_reconcile(limit)

    return app
