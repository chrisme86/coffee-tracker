package com.cmiethling.coffeetracker.notification.messaging;

import com.cmiethling.coffeetracker.events.BalanceLowEvent;
import com.cmiethling.coffeetracker.events.CoffeeConsumedEvent;
import com.cmiethling.coffeetracker.events.PaymentReceivedEvent;
import com.cmiethling.coffeetracker.events.TrackerEvent;
import com.cmiethling.coffeetracker.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

// an exception here means: retry, then dead letter queue (see application.yaml)
@Slf4j
@Component
@RequiredArgsConstructor
public class TrackerEventListener {

    private final NotificationService notificationService;

    private final ProcessedEventRepository processedEventRepository;

    // parameter type is the interface, so the converter takes the concrete record from the __TypeId__ header
    // message id = event id from the tracker outbox; a message without it is rejected and ends in the dead letter queue
    // one transaction: the event id is only stored together with the notification, a failed attempt leaves no trace
    @RabbitListener(queues = RabbitConfig.QUEUE)
    @Transactional
    public void on(final TrackerEvent event, @Header(AmqpHeaders.MESSAGE_ID) final String messageId) {
        // RabbitMQ delivers at least once, the same event can arrive twice
        if (this.processedEventRepository.markProcessed(UUID.fromString(messageId)) == 0) {
            log.info("Event {} already processed, skipped", messageId);
            return;
        }
        switch (event) {
            case final BalanceLowEvent balanceLow -> this.notificationService.balanceLow(balanceLow);
            case final PaymentReceivedEvent payment -> this.notificationService.paymentReceived(payment);
            // not bound to the queue, would only arrive through a manual binding
            case final CoffeeConsumedEvent ignored -> {
            }
        }
    }
}
