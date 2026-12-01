package com.cmiethling.coffeetracker.notification.messaging;

import com.cmiethling.coffeetracker.events.BalanceLowEvent;
import com.cmiethling.coffeetracker.events.CoffeeConsumedEvent;
import com.cmiethling.coffeetracker.events.PaymentReceivedEvent;
import com.cmiethling.coffeetracker.events.TrackerEvent;
import com.cmiethling.coffeetracker.notification.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

// sends events like the tracker would and checks what the service makes of them
// the listener works in its own thread, so the tests wait for the result instead of checking right away
// each test uses its own person id, so the tests don't see each other's notifications
// every message carries a message id (the event id), as sent by the tracker outbox
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class TrackerEventListenerIT {

    private static final Instant EVENT_TIME = Instant.parse("2026-11-25T09:30:00Z");

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private MockMvcTester mvc;

    @Test
    void balanceLowBecomesANotification() {
        send(BalanceLowEvent.ROUTING_KEY, new BalanceLowEvent(101, "Ben", -510, -500, EVENT_TIME));

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(this.mvc.get().uri("/notifications?personId=101"))
                .bodyJson().extractingPath("$[*].type").asArray().containsExactly("BALANCE_LOW"));
        assertThat(this.mvc.get().uri("/notifications?personId=101")).bodyJson().extractingPath("$[0].message").asString().startsWith("Hi Ben");
    }

    @Test
    void paymentReceivedBecomesANotification() {
        send(PaymentReceivedEvent.ROUTING_KEY, new PaymentReceivedEvent(1, 102, 1000, EVENT_TIME));

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(this.mvc.get().uri("/notifications?personId=102"))
                .bodyJson().extractingPath("$[*].type").asArray().containsExactly("PAYMENT_RECEIVED"));
    }

    @Test
    void coffeeConsumedIsNotDelivered() {
        send(CoffeeConsumedEvent.ROUTING_KEY, new CoffeeConsumedEvent(1, 103, "Espresso", 40, EVENT_TIME));
        // a second event for the same person as marker: when it is stored, the first one would have been processed too
        send(PaymentReceivedEvent.ROUTING_KEY, new PaymentReceivedEvent(2, 103, 500, EVENT_TIME));

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(this.mvc.get().uri("/notifications?personId=103"))
                .bodyJson().extractingPath("$[*].type").asArray().containsExactly("PAYMENT_RECEIVED"));
    }

    // the order follows the event time (newest first), not the order of arrival; the notification id only decides on equal times
    @Test
    void listIsNewestFirstAndCanBeFilteredByPerson() {
        // the newest event arrives first and gets the lowest notification id
        send(PaymentReceivedEvent.ROUTING_KEY, new PaymentReceivedEvent(3, 104, 200, EVENT_TIME.plusSeconds(60)));
        send(PaymentReceivedEvent.ROUTING_KEY, new PaymentReceivedEvent(4, 104, 100, EVENT_TIME));
        // same event time as the one before, arrives later: higher notification id, so it comes first
        send(PaymentReceivedEvent.ROUTING_KEY, new PaymentReceivedEvent(5, 104, 300, EVENT_TIME));
        send(PaymentReceivedEvent.ROUTING_KEY, new PaymentReceivedEvent(6, 105, 400, EVENT_TIME));

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(this.mvc.get().uri("/notifications?personId=104"))
                .bodyJson().extractingPath("$[*].message").asArray().containsExactly(
                        "Thank you, your payment of 2.00 EUR was received.",
                        "Thank you, your payment of 3.00 EUR was received.",
                        "Thank you, your payment of 1.00 EUR was received."));
        // without filter: notifications of all persons, also those of the other tests in this class, so only contains
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(this.mvc.get().uri("/notifications"))
                .bodyJson().extractingPath("$[*].personId").asArray().contains(104, 105));
    }

    // RabbitMQ delivers at least once: the same message id twice gives one notification
    @Test
    void duplicateEventIsProcessedOnce() {
        final var event = new PaymentReceivedEvent(7, 106, 500, EVENT_TIME);
        final var eventId = UUID.randomUUID();
        send(PaymentReceivedEvent.ROUTING_KEY, event, eventId);
        send(PaymentReceivedEvent.ROUTING_KEY, event, eventId);
        // marker with its own id: when it is stored, the duplicate before it was processed too
        send(PaymentReceivedEvent.ROUTING_KEY, new PaymentReceivedEvent(8, 106, 100, EVENT_TIME.plusSeconds(60)));

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(this.mvc.get().uri("/notifications?personId=106"))
                .bodyJson().extractingPath("$[*].message").asArray().containsExactly(
                        "Thank you, your payment of 1.00 EUR was received.",
                        "Thank you, your payment of 5.00 EUR was received."));
    }

    // broken JSON: conversion fails on every attempt, after the retries the message moves to the dead letter queue
    @Test
    void unreadableMessageEndsInTheDeadLetterQueue() {
        final var message = MessageBuilder.withBody("{not json".getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setHeader("__TypeId__", BalanceLowEvent.class.getName())
                .build();
        this.rabbitTemplate.send(TrackerEvent.EXCHANGE, BalanceLowEvent.ROUTING_KEY, message);

        final var deadLetter = this.rabbitTemplate.receive(RabbitConfig.DEAD_LETTER_QUEUE, 10_000);

        assertThat(deadLetter).isNotNull();
        assertThat(new String(deadLetter.getBody(), StandardCharsets.UTF_8)).isEqualTo("{not json");
    }

    // each event gets a new id, like the tracker outbox does
    private void send(final String routingKey, final TrackerEvent event) {
        send(routingKey, event, UUID.randomUUID());
    }

    private void send(final String routingKey, final TrackerEvent event, final UUID eventId) {
        this.rabbitTemplate.convertAndSend(TrackerEvent.EXCHANGE, routingKey, event, message -> {
            message.getMessageProperties().setMessageId(eventId.toString());
            return message;
        });
    }
}
