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

| Booking            | Amount | Balance afterwards   |
|--------------------|--------|----------------------|
| Payment            | +10.00 | 10.00                |
| Cappuccino         | -0.60  | 9.40                 |
| 17 more cappuccini | -10.20 | -0.80                |
| more drinks ...    |        | below -5.00: warning |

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

| Module                 | Content                                                               |
|------------------------|-----------------------------------------------------------------------|
| `tracker-api`          | OpenAPI spec (API first) and the Spring interfaces generated from it  |
| `events`               | Event records shared by publisher and consumer                        |
| `tracker-service`      | Persons, products, consumptions, payments, balance; publishes events  |
| `notification-service` | Consumes events and stores notifications, failed messages go to a DLQ |

Inside `tracker-service` the code is organized by feature (`person`, `product`, `consumption`, `payment`, `balance`, `outbox`, `messaging`), each with controller, service, repository and entity.

### Booking a drink

```mermaid
sequenceDiagram
    participant C as Client
    participant S as ConsumptionService
    participant DB as PostgreSQL
    participant P as OutboxPublisher
    participant MQ as RabbitMQ
    C ->> S: POST /persons/1/consumptions
    S ->> DB: insert consumption (price snapshot)
    S ->> DB: insert CoffeeConsumed into outbox_event
    S ->> DB: query the sums of payments and consumptions (balance)
    opt booking crossed the threshold
        S ->> DB: insert BalanceLow into outbox_event
    end
    S ->> DB: commit (booking and events together)
    S ->> C: 201 Created
    loop every 500 ms
        P ->> DB: lock pending events (FOR UPDATE SKIP LOCKED)
        P ->> MQ: send, wait for publisher confirms
        P ->> DB: mark as published
    end
```

The events are stored in the same transaction as the booking (transactional outbox), so a booking never exists without its events and no event is sent for a rolled back booking. If RabbitMQ is down, the events stay in the outbox and are sent once it is back; the gauge `outbox.pending` shows how many are waiting.

### Events

All events go to the topic exchange `coffee.events`; consumers bind their own queues by routing key. The notification service binds its queue `notification` to `balance.low` and `payment.received`. A message that still fails after three attempts goes to `notification.dlq`.

Delivery is at least once: an event can arrive twice, for example when the publisher crashes between sending and marking it as published. Each message carries the outbox event id as AMQP message id, and the notification service stores processed ids in `processed_event` (idempotent consumer), so a duplicate is skipped.

| Event                  | Routing key        | When                                           |
|------------------------|--------------------|------------------------------------------------|
| `CoffeeConsumedEvent`  | `coffee.consumed`  | a drink was booked                             |
| `PaymentReceivedEvent` | `payment.received` | money was paid in                              |
| `BalanceLowEvent`      | `balance.low`      | a booking took the balance below the threshold |

## Design decisions

- **API first:** the OpenAPI spec is written by hand, the Spring interfaces and DTOs are generated from it, so code and contract can't drift apart.
- **Balance is computed, not stored:** no second value that could contradict the bookings.
- **Price snapshot in the consumption:** a price change never alters old bookings. Amounts are integer cents.
- **Persons are deactivated, not deleted:** their bookings stay valid, new ones are rejected with 409.
- **One database per service:** the notification service only knows what it learns from events.
- **Events describe what happened, not who needs it:** `coffee.consumed` has no consumer yet, a new one only has to bind a queue.
- **Transactional outbox and idempotent consumer:** see [Events](#events); no event is lost, duplicates are skipped.
- **Null safety at compile time:** JSpecify annotations, checked by NullAway, which fails the build.

Left out on purpose: authentication, a frontend, cleanup of old rows in `outbox_event` and `processed_event`, backoff while RabbitMQ is down.

## Tests

Unit tests (`*Test`) use Mockito and a fixed clock. Integration tests (`*IT`) run the whole application against real PostgreSQL and RabbitMQ containers (Testcontainers), including duplicate delivery, the dead letter queue and what really arrives in RabbitMQ.

## Tech stack

Java 21, Spring Boot 4, Spring Data JPA, Flyway, PostgreSQL 18, RabbitMQ 4, OpenAPI Generator, springdoc, JSpecify with NullAway, Lombok, JUnit 5, Mockito, Testcontainers, Docker, Kubernetes, AWS EC2 with Systems Manager, GitHub Actions.

## Build and CI

- `Dockerfile` (one for both services, `--build-arg SERVICE=...`): Maven build stage, then a JRE-only image with the Spring Boot jar extracted into layers, running as a non-root user.
- `.github/workflows/ci.yml`: on every push to `main` and every pull request, `mvn verify` with all unit and integration tests (Testcontainers on the runner's Docker). Pull requests then check that both images build. On `main`, a second job builds both images and pushes them to the GitHub Container Registry, tagged with the short commit SHA and `latest`: `ghcr.io/chrisme86/coffee-tracker-tracker-service` and `ghcr.io/chrisme86/coffee-tracker-notification-service`. Only the newest 4 versions per
  image are kept. Changes to Markdown, `docs/` or the Dependabot configuration do not start the workflow.
- `.github/dependabot.yml`: once a month one grouped pull request each for Maven, GitHub Actions and the Compose images, new releases only after a 7 day cooldown. The Dockerfile tags float (`21-jre-alpine`) and get patches with every build. Major updates of Spring Boot, Java and PostgreSQL are left out, they are planned migrations. Security updates come at any time.

## Running locally

```bash
docker compose up -d          # PostgreSQL on 5432, RabbitMQ on 5673 (management UI on 15673)
mvn clean verify              # build, unit and integration tests (needs Docker and JDK 21)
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

## Running on Kubernetes

Plain manifests with Kustomize in `k8s/`, for a local [kind](https://kind.sigs.k8s.io) cluster: three tracker pods, two notification pods, PostgreSQL and RabbitMQ as StatefulSets with their own volumes.

```bash
kind create cluster --config k8s/kind-cluster.yaml
docker compose --profile app build
kind load docker-image coffee-tracker-tracker-service:latest coffee-tracker-notification-service:latest --name coffee
kubectl apply -k k8s
kubectl -n coffee wait --for=condition=Ready pod --all --timeout=5m
```

Tracker: http://localhost:9100, notifications: http://localhost:9101/notifications. Delete everything with `kind delete cluster --name coffee`.

For Postman, import [docs/postman/kind.postman_environment.json](docs/postman/kind.postman_environment.json) and select the environment `Coffee Tracker - kind`: it points `baseUrl` and `notificationUrl` to the cluster ports. Without an environment, the collection uses 8100 and 8101.

Every tracker pod runs its own outbox publisher; `FOR UPDATE SKIP LOCKED` lets them share the pending events instead of sending them twice. The readiness probe does not depend on RabbitMQ, so bookings still work while it is down. `outbox.pending` is read from the shared database, every pod reports the same value (take the maximum, not the sum).

The credentials in `k8s/config.yaml` are for the demo only, and PostgreSQL and RabbitMQ run as single instances.

## Running on AWS

The same Compose setup runs on an EC2 instance that has no inbound port at all. Access goes through [AWS Systems Manager Session Manager](https://docs.aws.amazon.com/systems-manager/latest/userguide/session-manager.html), SSH runs inside that channel and carries the port forwarding. The instance runs the images that CI tested and pushed to the GitHub Container Registry, nothing is built there.

Prerequisites:

- EC2 instance with Ubuntu and at least 4 GB RAM, a security group without inbound rules, and an SSH key pair
- [instance profile](https://docs.aws.amazon.com/systems-manager/latest/userguide/setup-instance-permissions.html) with the policy `AmazonSSMManagedInstanceCore` (the SSM agent is preinstalled on Ubuntu images)
- [Docker Engine](https://docs.docker.com/engine/install/ubuntu/) with the Compose plugin on the instance, the user `ubuntu` in the group `docker`
- on the own computer: AWS CLI v2, the [Session Manager plugin](https://docs.aws.amazon.com/systems-manager/latest/userguide/session-manager-working-with-install-plugin.html), credentials that may [start SSH sessions](https://docs.aws.amazon.com/systems-manager/latest/userguide/session-manager-getting-started-enable-ssh-connections.html) on the instance

SSH host entry in `~/.ssh/config` (instance ID as host name, there is no public SSH port):

```
Host coffee-vm
    HostName <INSTANCE_ID>
    User ubuntu
    IdentityFile ~/.ssh/<KEY_FILE>
    ProxyCommand aws ssm start-session --region <REGION> --target %h --document-name AWS-StartSSHSession --parameters portNumber=%p
    LocalForward 8200 localhost:8100
    LocalForward 8201 localhost:8101
```

Start, deploy, stop:

```bash
aws ec2 start-instances --instance-ids <INSTANCE_ID>
ssh coffee-vm      # keep this session open, it holds the tunnel
aws/deploy.sh      # second terminal: pull compose files and images on the instance, restart changed containers
aws ec2 stop-instances --instance-ids <INSTANCE_ID>
```

`deploy.sh` deploys `latest`, `aws/deploy.sh a0067ff` deploys the images of that commit (also for a rollback). It uses the host `coffee-vm`, another one with `SSH_HOST=<host> aws/deploy.sh`.

While the SSH session is open: tracker at http://localhost:8200, notifications at http://localhost:8201/notifications. For Postman, import [docs/postman/aws.postman_environment.json](docs/postman/aws.postman_environment.json) and select the environment `Coffee Tracker - aws`.

[`docker-compose.aws.yml`](docker-compose.aws.yml) adds what the instance needs on top of `docker-compose.yml`: the registry images instead of a local build, ports bound to `127.0.0.1` only, `restart: unless-stopped` so the stack comes back after a restart of the instance, and memory limits so the stack fits next to other workloads. The deploy script writes a `.env` there, so plain `docker compose ps`, `logs` or `up -d` uses both files and the deployed image tag.
