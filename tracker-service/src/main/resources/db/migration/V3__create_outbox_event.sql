-- transactional outbox: events are written here in the transaction of the booking and sent to RabbitMQ afterwards
CREATE TABLE outbox_event
(
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- sent as AMQP message id, consumers use it to detect duplicates
    event_id     UUID         NOT NULL UNIQUE,
    -- class name of the event record, sent as __TypeId__ header for the JSON converter
    event_type   VARCHAR(200) NOT NULL,
    routing_key  VARCHAR(100) NOT NULL,
    payload      JSONB        NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    -- null until RabbitMQ confirmed the message
    published_at TIMESTAMPTZ
);

-- the publisher only looks for unsent events, the partial index stays small
CREATE INDEX outbox_event_pending_idx ON outbox_event (id) WHERE published_at IS NULL;
