# Coffee Tracker

[![CI](https://github.com/chrisme86/coffee-tracker/actions/workflows/ci.yml/badge.svg)](https://github.com/chrisme86/coffee-tracker/actions/workflows/ci.yml)

Backend for an office coffee fund: people take drinks, pay money into a shared cash box, and the service keeps track of who owes what.

## The idea

Many offices have a coffee machine paid for by everyone. Instead of a tally sheet next to the machine, each drink is booked through a REST API:

- **Product:** something you can take, with a current price (Espresso 0.40 EUR, Cappuccino 0.60 EUR).
- **Consumption:** "Anna took an Espresso at 08:15". It stores the product name and price at that moment, so later price changes don't alter old bookings.
- **Payment:** "Anna put 10.00 EUR into the cash box".
- **Balance:** all payments minus all consumptions of a person. It is calculated on every request, never stored.

A negative balance means the person owes money to the fund, a positive one is credit.

| Booking            | Amount    | Balance afterwards |
|--------------------|-----------|--------------------|
| Payment            | +10.00    | 10.00              |
| Cappuccino         | -0.60     | 9.40               |
| 17 more cappuccini | -10.20    | -0.80              |
| more drinks ...    |           | below -5.00: warning |

When a booking takes the balance below a threshold (default -5.00 EUR), the tracker sends a `BalanceLow` event, and the notification service reminds the person to pay.

## Architecture

```mermaid
flowchart LR
    C[REST client / Swagger UI] --> T[tracker-service :8100]
    T --> TDB[(PostgreSQL<br>tracker)]
    T -- events --> X{{RabbitMQ<br>exchange coffee.events}}
    X --> N[notification-service :8101]
    N --> NDB[(PostgreSQL<br>notification)]
```

| Module                 | Content                                                                 |
|------------------------|-------------------------------------------------------------------------|
| `tracker-api`          | OpenAPI spec (API first) and the Spring interfaces generated from it    |
| `events`               | Event records shared by publisher and consumer                         |
| `tracker-service`      | Persons, products, consumptions, payments, balance; publishes events   |
| `notification-service` | Consumes events and stores notifications, failed messages go to a DLQ   |

Inside `tracker-service` the code is organized by feature (`person`, `product`, `consumption`, `payment`, `balance`, `outbox`, `messaging`), each with controller, service, repository and entity.

### Booking a drink

```mermaid
sequenceDiagram
    participant C as Client
    participant S as ConsumptionService
    participant DB as PostgreSQL
    participant P as OutboxPublisher
    participant MQ as RabbitMQ
    C->>S: POST /persons/1/consumptions
    S->>DB: insert consumption (price snapshot)
    S->>DB: sum payments and consumptions
    S->>DB: insert CoffeeConsumed (and BalanceLow if the threshold was crossed) into outbox_event
    S->>DB: commit (booking and events together)
    S->>C: 201 Created
    loop every 500 ms
        P->>DB: lock pending events (FOR UPDATE SKIP LOCKED)
        P->>MQ: send, wait for publisher confirms
        P->>DB: mark as published
    end
```

The events are stored in the same transaction as the booking (transactional outbox), so a booking never exists without its events and no event is sent for a rolled back booking. If RabbitMQ is down, the events stay in the outbox and are sent once it is back; the gauge `outbox.pending` shows how many are waiting.

### Events

All events go to the topic exchange `coffee.events`; consumers bind their own queues by routing key. The notification service binds its queue `notification` to `balance.low` and `payment.received`. A message that still fails after three attempts goes to `notification.dlq`.

Delivery is at least once: an event can arrive twice, for example when the publisher crashes between sending and marking it as published. Each message carries the outbox event id as AMQP message id, and the notification service stores processed ids in `processed_event` (idempotent consumer), so a duplicate is skipped.

| Event                  | Routing key        | When                                              |
|------------------------|--------------------|---------------------------------------------------|
| `CoffeeConsumedEvent`  | `coffee.consumed`  | a drink was booked                                |
| `PaymentReceivedEvent` | `payment.received` | money was paid in                                 |
| `BalanceLowEvent`      | `balance.low`      | a booking took the balance below the threshold    |

## Tech stack

Java 21, Spring Boot 4, Spring Data JPA, Flyway, PostgreSQL 18, RabbitMQ 4, OpenAPI Generator, springdoc, JSpecify with NullAway, Lombok, JUnit 5, Mockito, Testcontainers, Docker, GitHub Actions.

## Build and CI

- `Dockerfile` (one for both services, `--build-arg SERVICE=...`): Maven build stage, then a JRE-only image with the Spring Boot jar extracted into layers, running as a non-root user.
- `.github/workflows/ci.yml`: on every push to `main` and every pull request, `mvn verify` with all unit and integration tests (Testcontainers on the runner's Docker), then both images are built.

## Running locally

```bash
docker compose up -d          # PostgreSQL on 5432, RabbitMQ on 5673 (management UI on 15673)
mvn clean verify              # build, unit and integration tests (needs Docker)
java -jar tracker-service/target/tracker-service-0.1.0-SNAPSHOT.jar
java -jar notification-service/target/notification-service-0.1.0-SNAPSHOT.jar
```

Or everything in Docker, without a local JDK or Maven:

```bash
docker compose --profile app up -d --build   # PostgreSQL, RabbitMQ and both services
```

Plain `docker compose up -d` still starts only PostgreSQL and RabbitMQ, so the services can run in the IDE.

Without an active profile the tracker starts with the profile `local`, which adds sample data to an empty database: Anna with credit, Ben just above the warning threshold, Carla deactivated.

- Swagger UI: http://localhost:8100/swagger-ui.html
- Health: http://localhost:8100/actuator/health and http://localhost:8101/actuator/health
- Outbox backlog (events not yet sent to RabbitMQ): http://localhost:8100/actuator/metrics/outbox.pending
- Notifications: http://localhost:8101/notifications (optionally `?personId=2`)
- RabbitMQ management: http://localhost:15673 (user `coffee`, password `coffee`)
- Postman collection: [docs/postman/coffee-tracker.postman_collection.json](docs/postman/coffee-tracker.postman_collection.json)
