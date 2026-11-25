-- messages for persons, created from tracker events
-- person_id without foreign key: persons live in the tracker database, this service only knows their id
CREATE TABLE notification
(
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    person_id  BIGINT       NOT NULL,
    type       VARCHAR(30)  NOT NULL,
    message    VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL
);

-- list per person newest first
CREATE INDEX notification_person_idx ON notification (person_id, created_at DESC);
