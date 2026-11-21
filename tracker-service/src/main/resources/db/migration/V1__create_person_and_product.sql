-- persons are only deactivated, never deleted, so their bookings stay valid
CREATE TABLE person
(
    id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name   VARCHAR(100) NOT NULL,
    active BOOLEAN      NOT NULL DEFAULT TRUE
);

-- current price in cent; bookings will store their own price at booking time
CREATE TABLE product
(
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    price_cents INTEGER      NOT NULL CHECK (price_cents >= 0)
);
