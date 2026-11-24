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
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;

import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

// what really arrives in RabbitMQ: the test binds its own queue to the exchange, like a consumer would
class EventsIT extends ApiIntegrationTest {

    private static final long TIMEOUT_MILLIS = 5000;

    // receives all routing keys; created and deleted per test, so a test only sees its own events
    private static final String QUEUE = "events-it";

    @Autowired
    private AmqpAdmin amqpAdmin;

    @Autowired
    private RabbitTemplate rabbitTemplate;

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

        assertThat(this.rabbitTemplate.receiveAndConvert(QUEUE, 1000)).isNull();
    }

    private HttpStatus book(final long person, final long product) {
        return HttpStatus.valueOf(postJson("/persons/" + person + "/consumptions", "{\"productId\":" + product + "}").exchange().getResponse().getStatus());
    }

    // waits for the next message, converted back into the event record by the JSON converter
    private Object receive() {
        return Objects.requireNonNull(this.rabbitTemplate.receiveAndConvert(QUEUE, TIMEOUT_MILLIS), "no event within timeout");
    }
}
