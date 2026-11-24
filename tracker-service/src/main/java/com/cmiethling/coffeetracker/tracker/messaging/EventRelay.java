package com.cmiethling.coffeetracker.tracker.messaging;

import com.cmiethling.coffeetracker.events.BalanceLowEvent;
import com.cmiethling.coffeetracker.events.CoffeeConsumedEvent;
import com.cmiethling.coffeetracker.events.PaymentReceivedEvent;
import com.cmiethling.coffeetracker.events.TrackerEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

// services publish events inside their transaction, they are sent to RabbitMQ only after the commit
@Slf4j
@Component
@RequiredArgsConstructor
public class EventRelay {

    private final RabbitTemplate rabbitTemplate;

    // default phase AFTER_COMMIT: a rolled back booking sends nothing
    @TransactionalEventListener
    public void send(final TrackerEvent event) {
        final var routingKey = switch (event) {
            case final CoffeeConsumedEvent ignored -> CoffeeConsumedEvent.ROUTING_KEY;
            case final PaymentReceivedEvent ignored -> PaymentReceivedEvent.ROUTING_KEY;
            case final BalanceLowEvent ignored -> BalanceLowEvent.ROUTING_KEY;
        };
        try {
            this.rabbitTemplate.convertAndSend(TrackerEvent.EXCHANGE, routingKey, event);
        } catch (final AmqpException e) {
            // the booking is already committed, so the client gets its 201; the event is lost (gap closed by an outbox)
            log.error("Could not send {} to RabbitMQ", event, e);
        }
    }
}
