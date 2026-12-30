-- What state is each order in?
CREATE TABLE orders (
    order_id             text        PRIMARY KEY CHECK (length(trim(order_id)) > 0),
    quantity             bigint      NOT NULL CHECK (quantity > 0),
    filled_quantity      bigint      NOT NULL DEFAULT 0,
    status               text        NOT NULL,
    needs_reconciliation boolean     NOT NULL DEFAULT false,
    version              bigint      NOT NULL DEFAULT 0 CHECK (version >= 0),
    created_at           timestamptz NOT NULL DEFAULT now(),
    updated_at           timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT filled_within_order CHECK (filled_quantity BETWEEN 0 AND quantity),
    CONSTRAINT filled_means_all CHECK (status <> 'FILLED' OR filled_quantity = quantity),
    CONSTRAINT known_status CHECK (status IN ('PENDING_SUBMIT', 'ACCEPTED', 'PARTIALLY_FILLED',
        'FILLED', 'CANCEL_PENDING', 'CANCELLED', 'REJECTED', 'UNKNOWN'))
);

-- How did it get there? The sequence is the order's version after the event.
CREATE TABLE order_events (
    order_id      text        NOT NULL REFERENCES orders (order_id),
    event_id      text        NOT NULL CHECK (length(trim(event_id)) > 0),
    sequence      bigint      NOT NULL CHECK (sequence > 0),
    event_type    text        NOT NULL,
    fill_quantity bigint      CHECK (fill_quantity > 0),
    reject_reason text,
    outcome       text        NOT NULL,
    received_at   timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (order_id, event_id),
    CONSTRAINT one_event_per_step UNIQUE (order_id, sequence),
    CONSTRAINT known_event CHECK (event_type IN ('ACKNOWLEDGED', 'REJECTED', 'FILLED',
        'CANCEL_REQUESTED', 'CANCELLED', 'ACKNOWLEDGEMENT_TIMED_OUT')),
    CONSTRAINT fill_has_quantity CHECK ((event_type = 'FILLED') = (fill_quantity IS NOT NULL)),
    CONSTRAINT rejection_has_reason CHECK ((event_type = 'REJECTED') = (reject_reason IS NOT NULL)),
    -- DUPLICATE is missing on purpose. A duplicate adds no row.
    CONSTRAINT known_outcome CHECK (outcome IN ('APPLIED', 'STALE', 'CONFLICT'))
);

-- History is never rewritten.
CREATE FUNCTION refuse_history_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'order_events is append-only';
END;
$$;

CREATE TRIGGER order_events_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE ON order_events
    FOR EACH STATEMENT EXECUTE FUNCTION refuse_history_change();
