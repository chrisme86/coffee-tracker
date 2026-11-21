-- a booking is a receipt: it keeps product name and price as they were at booking time
CREATE TABLE consumption
(
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    person_id    BIGINT       NOT NULL REFERENCES person (id),
    product_id   BIGINT       NOT NULL REFERENCES product (id),
    product_name VARCHAR(100) NOT NULL,
    price_cents  INTEGER      NOT NULL CHECK (price_cents >= 0),
    consumed_at  TIMESTAMPTZ  NOT NULL
);

-- list per person newest first, sum per person for the balance
CREATE INDEX consumption_person_idx ON consumption (person_id, consumed_at DESC);

CREATE TABLE payment
(
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    person_id    BIGINT      NOT NULL REFERENCES person (id),
    amount_cents INTEGER     NOT NULL CHECK (amount_cents > 0),
    paid_at      TIMESTAMPTZ NOT NULL
);

CREATE INDEX payment_person_idx ON payment (person_id, paid_at DESC);
