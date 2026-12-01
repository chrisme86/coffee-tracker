package com.cmiethling.coffeetracker.tracker.messaging;

import com.cmiethling.coffeetracker.events.BalanceLowEvent;
import com.cmiethling.coffeetracker.events.CoffeeConsumedEvent;
import com.cmiethling.coffeetracker.events.PaymentReceivedEvent;
import com.cmiethling.coffeetracker.events.TrackerEvent;
import com.cmiethling.coffeetracker.tracker.ApiIntegrationTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

// what really arrives in RabbitMQ: the test binds its own queue to the exchange, like a consumer would
// events go through the outbox, the OutboxPublisher sends them within the poll interval (100ms in application-test.yaml)
class EventsIT extends ApiIntegrationTest {

    private static final long TIMEOUT_MILLIS = 5000;

    // receives all routing keys; created and deleted per test, so a test only sees its own events
    private static final String QUEUE = "events-it";

    @Autowired
    private AmqpAdmin amqpAdmin;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private JsonMapper jsonMapper;

    @BeforeEach
    void bindQueue() {
        // durable: RabbitMQ 4 no longer allows transient queues that are not exclusive
        final var queue = new Queue(QUEUE);
        this.amqpAdmin.declareQueue(queue);
        this.amqpAdmin.declareBinding(BindingBuilder.bind(queue).to(new TopicExchange(TrackerEvent.EXCHANGE)).with("#"));
    }

    @AfterEach
    void deleteQueue() {
        this.amqpAdmin.deleteQueue(QUEUE);
    }

    @Test
    void bookingBelowTheThresholdSendsCoffeeConsumedAndBalanceLow() {
        final var person = createPerson("Hanna");
        final var product = createProduct("Latte", 300);

        // -300, then -600: the second booking crosses -500
        assertThat(book(person, product)).isEqualTo(HttpStatus.CREATED);
        assertThat(book(person, product)).isEqualTo(HttpStatus.CREATED);

        assertThat(receive()).isInstanceOf(CoffeeConsumedEvent.class);
        assertThat(receive()).isInstanceOf(CoffeeConsumedEvent.class);
        assertThat(receive()).isInstanceOfSatisfying(BalanceLowEvent.class, event -> {
            assertThat(event.personName()).isEqualTo("Hanna");
            assertThat(event.balanceCents()).isEqualTo(-600);
        });
    }

    @Test
    void paymentSendsPaymentReceived() {
        final var person = createPerson("Ida");

        postJson("/persons/" + person + "/payments", "{\"amountCents\":500}").exchange();

        assertThat(receive()).isInstanceOfSatisfying(PaymentReceivedEvent.class, event -> assertThat(event.amountCents()).isEqualTo(500));
    }

    @Test
    void rejectedBookingSendsNothing() {
        final var person = createPerson("Jonas");
        final var product = createProduct("Mocha", 50);
        this.mvc.delete().uri("/persons/{id}", person).exchange();

        assertThat(book(person, product)).isEqualTo(HttpStatus.CONFLICT);

        assertThat(this.rabbitTemplate.receive(QUEUE, 1000)).isNull();
    }

    // the message id is the event id from the outbox row, which is marked as sent after RabbitMQ confirmed it
    @Test
    void sentEventCarriesItsOutboxIdAndIsMarkedPublished() {
        final var person = createPerson("Kai");

        postJson("/persons/" + person + "/payments", "{\"amountCents\":300}").exchange();

        final var eventId = UUID.fromString(Objects.requireNonNull(receiveMessage().getMessageProperties().getMessageId()));
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(this.jdbcClient.sql("SELECT count(*) FROM outbox_event WHERE event_id = ? AND published_at IS NOT NULL")
                .param(eventId).query(Long.class).single()).isEqualTo(1));
    }

    private HttpStatus book(final long person, final long product) {
        return HttpStatus.valueOf(postJson("/persons/" + person + "/consumptions", "{\"productId\":" + product + "}").exchange().getResponse().getStatus());
    }

    // waits for the next message, converted back into the event record like the converter of a consumer does
    private Object receive() {
        return new JacksonJsonMessageConverter(this.jsonMapper, TrackerEvent.class.getPackageName()).fromMessage(receiveMessage());
    }

    private Message receiveMessage() {
        return Objects.requireNonNull(this.rabbitTemplate.receive(QUEUE, TIMEOUT_MILLIS), "no event within timeout");
    }
}
