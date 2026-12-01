package com.cmiethling.coffeetracker.tracker.outbox;

import com.cmiethling.coffeetracker.events.PaymentReceivedEvent;
import com.cmiethling.coffeetracker.events.TrackerEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitOperations;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.DefaultJacksonJavaTypeMapper;

import java.net.ConnectException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// unit test: what is sent and when an event counts as published; RabbitMQ and the repository are mocks
@ExtendWith(MockitoExtension.class)
class OutboxPublisherTest {

    private static final Instant NOW = Instant.parse("2026-11-27T10:00:00Z");

    private static final UUID EVENT_ID = UUID.fromString("0b6f1c9e-5f1a-4c2e-9a39-6a1f0d2b7c11");

    @Mock
    private OutboxEventRepository outboxEventRepository;

    @Mock
    private RabbitTemplate rabbitTemplate;

    // the channel the publisher works with inside rabbitTemplate.invoke
    @Mock
    private RabbitOperations operations;

    private OutboxPublisher outboxPublisher;

    private OutboxEvent event;

    @BeforeEach
    void setUp() {
        this.outboxPublisher = new OutboxPublisher(this.outboxEventRepository, this.rabbitTemplate, Clock.fixed(NOW, ZoneOffset.UTC));
        this.event = new OutboxEvent(EVENT_ID, PaymentReceivedEvent.class.getName(), PaymentReceivedEvent.ROUTING_KEY, "{\"paymentId\":1}", NOW.minusSeconds(1));
        when(this.outboxEventRepository.lockPending(anyInt())).thenReturn(List.of(this.event));
    }

    @Test
    void sendsPendingEventsAndMarksThemPublished() {
        // invoke runs the callback with the channel mock
        when(this.rabbitTemplate.invoke(any())).thenAnswer(invocation -> invocation.<RabbitOperations.OperationsCallback<?>>getArgument(0).doInRabbit(this.operations));

        this.outboxPublisher.publishPending();

        final var sent = ArgumentCaptor.forClass(Message.class);
        verify(this.operations).send(eq(TrackerEvent.EXCHANGE), eq(PaymentReceivedEvent.ROUTING_KEY), sent.capture());
        verify(this.operations).waitForConfirmsOrDie(anyLong());
        final var properties = sent.getValue().getMessageProperties();
        assertThat(properties.getMessageId()).isEqualTo(EVENT_ID.toString());
        assertThat((String) properties.getHeader(DefaultJacksonJavaTypeMapper.DEFAULT_CLASSID_FIELD_NAME)).isEqualTo(PaymentReceivedEvent.class.getName());
        assertThat(new String(sent.getValue().getBody(), StandardCharsets.UTF_8)).isEqualTo("{\"paymentId\":1}");
        assertThat(this.event.getPublishedAt()).isEqualTo(NOW);
    }

    @Test
    void brokerDownKeepsEventsPending() {
        when(this.rabbitTemplate.invoke(any())).thenThrow(new AmqpConnectException(new ConnectException("Connection refused")));

        this.outboxPublisher.publishPending();

        assertThat(this.event.getPublishedAt()).isNull();
    }
}
