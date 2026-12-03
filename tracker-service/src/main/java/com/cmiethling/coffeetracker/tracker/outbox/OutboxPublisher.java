package com.cmiethling.coffeetracker.tracker.outbox;

import com.cmiethling.coffeetracker.events.TrackerEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.DefaultJacksonJavaTypeMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;

// sends pending outbox events to RabbitMQ; an event is marked as sent only after RabbitMQ confirmed it
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPublisher {

    private static final int BATCH_SIZE = 100;

    private static final long CONFIRM_TIMEOUT_MILLIS = 5000;

    private final OutboxEventRepository outboxEventRepository;

    private final RabbitTemplate rabbitTemplate;

    private final Clock clock;

    // fixedDelay: the next run starts after the previous one finished, runs never overlap
    @Scheduled(fixedDelayString = "${coffee.outbox.poll-interval}")
    @Transactional
    public void publishPending() {
        final var pending = this.outboxEventRepository.lockPending(BATCH_SIZE);
        if (pending.isEmpty()) {
            return;
        }
        try {
            send(pending);
        } catch (final AmqpException e) {
            // nothing is marked, the next run tries again; events can't get lost, but may arrive twice
            log.warn("Could not send {} outbox events to RabbitMQ, retrying later: {}", pending.size(), e.getMessage());
            return;
        }
        final var now = this.clock.instant();
        pending.forEach(event -> event.markPublished(now));
        log.debug("Sent {} outbox events", pending.size());
    }

    // one channel for the batch; waits until RabbitMQ confirmed all messages (publisher confirms)
    private void send(final List<OutboxEvent> pending) {
        this.rabbitTemplate.invoke(operations -> {
            pending.forEach(event -> operations.send(TrackerEvent.EXCHANGE, event.getRoutingKey(), toMessage(event)));
            operations.waitForConfirmsOrDie(CONFIRM_TIMEOUT_MILLIS);
            return pending.size();
        });
    }

    // the payload is already JSON, so the message is built directly instead of using the converter
    static Message toMessage(final OutboxEvent event) {
        final var properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setContentEncoding(StandardCharsets.UTF_8.name());

        // unique per event, not per event type: the consumer uses it to detect a second delivery
        properties.setMessageId(event.getEventId().toString());
        // the consumer's JSON converter creates the record class named in this header
        properties.setHeader(DefaultJacksonJavaTypeMapper.DEFAULT_CLASSID_FIELD_NAME, event.getEventType());

        return new Message(event.getPayload().getBytes(StandardCharsets.UTF_8), properties);
    }
}
