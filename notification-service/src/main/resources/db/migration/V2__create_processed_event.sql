-- idempotent consumer: ids of events already processed, a second delivery of the same event is skipped
CREATE TABLE processed_event
(
    event_id     UUID PRIMARY KEY,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
