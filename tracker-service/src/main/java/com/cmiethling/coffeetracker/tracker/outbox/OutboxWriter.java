package com.cmiethling.coffeetracker.tracker.outbox;

import com.cmiethling.coffeetracker.events.BalanceLowEvent;
import com.cmiethling.coffeetracker.events.CoffeeConsumedEvent;
import com.cmiethling.coffeetracker.events.PaymentReceivedEvent;
import com.cmiethling.coffeetracker.events.TrackerEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.util.UUID;

// services publish events inside their transaction, this stores them in the outbox table of the same transaction
@Component
@RequiredArgsConstructor
public class OutboxWriter {

    private final OutboxEventRepository outboxEventRepository;

    private final JsonMapper jsonMapper;

    private final Clock clock;

    // plain @EventListener runs right away in the caller's transaction: booking and event are committed or rolled back together
    // MANDATORY: fails if a service publishes an event without a transaction
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void write(final TrackerEvent event) {
        final var routingKey = switch (event) {
            case final CoffeeConsumedEvent ignored -> CoffeeConsumedEvent.ROUTING_KEY;
            case final PaymentReceivedEvent ignored -> PaymentReceivedEvent.ROUTING_KEY;
            case final BalanceLowEvent ignored -> BalanceLowEvent.ROUTING_KEY;
        };
        this.outboxEventRepository.save(new OutboxEvent(UUID.randomUUID(), event.getClass().getName(), routingKey, this.jsonMapper.writeValueAsString(event),
                this.clock.instant()));
    }
}
