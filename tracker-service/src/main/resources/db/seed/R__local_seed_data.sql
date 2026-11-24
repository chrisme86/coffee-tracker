-- sample data for local development, only in the "local" profile (see application-local.yaml)
-- repeatable migration: runs after all versioned ones; inserts only into an empty database
DO
$$
    DECLARE
        anna       BIGINT;
        ben        BIGINT;
        carla      BIGINT;
        espresso   BIGINT;
        cappuccino BIGINT;
        latte      BIGINT;
        tea        BIGINT;
    BEGIN
        IF EXISTS (SELECT 1 FROM person) OR EXISTS (SELECT 1 FROM product) THEN
            RETURN;
        END IF;

        INSERT INTO product (name, price_cents) VALUES ('Espresso', 40) RETURNING id INTO espresso;
        INSERT INTO product (name, price_cents) VALUES ('Cappuccino', 60) RETURNING id INTO cappuccino;
        INSERT INTO product (name, price_cents) VALUES ('Latte Macchiato', 70) RETURNING id INTO latte;
        INSERT INTO product (name, price_cents) VALUES ('Tea', 30) RETURNING id INTO tea;

        INSERT INTO person (name) VALUES ('Anna') RETURNING id INTO anna;
        INSERT INTO person (name) VALUES ('Ben') RETURNING id INTO ben;
        INSERT INTO person (name, active) VALUES ('Carla', FALSE) RETURNING id INTO carla;

        -- Anna: credit of 8.50; her first espresso still shows the old price of 0.30
        INSERT INTO payment (person_id, amount_cents, paid_at) VALUES (anna, 1000, now() - INTERVAL '10 days');
        INSERT INTO consumption (person_id, product_id, product_name, price_cents, consumed_at)
        VALUES (anna, espresso, 'Espresso', 30, now() - INTERVAL '9 days'),
               (anna, cappuccino, 'Cappuccino', 60, now() - INTERVAL '2 days'),
               (anna, cappuccino, 'Cappuccino', 60, now() - INTERVAL '1 day');

        -- Ben: balance -4.70, the next Espresso takes him below -5.00 and sends BalanceLow
        INSERT INTO payment (person_id, amount_cents, paid_at) VALUES (ben, 200, now() - INTERVAL '14 days');
        INSERT INTO consumption (person_id, product_id, product_name, price_cents, consumed_at)
        SELECT ben, latte, 'Latte Macchiato', 70, now() - make_interval(days => day)
        FROM generate_series(1, 8) AS day;
        INSERT INTO consumption (person_id, product_id, product_name, price_cents, consumed_at)
        VALUES (ben, espresso, 'Espresso', 40, now() - INTERVAL '3 hours'),
               (ben, espresso, 'Espresso', 40, now() - INTERVAL '2 hours'),
               (ben, tea, 'Tea', 30, now() - INTERVAL '1 hour');

        -- Carla: deactivated, bookings for her are rejected with 409
        INSERT INTO consumption (person_id, product_id, product_name, price_cents, consumed_at)
        VALUES (carla, tea, 'Tea', 30, now() - INTERVAL '20 days');
    END
$$;
