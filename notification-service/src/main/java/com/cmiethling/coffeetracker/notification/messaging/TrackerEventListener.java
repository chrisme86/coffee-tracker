package com.cmiethling.coffeetracker.notification.messaging;

import com.cmiethling.coffeetracker.events.BalanceLowEvent;
import com.cmiethling.coffeetracker.events.CoffeeConsumedEvent;
import com.cmiethling.coffeetracker.events.PaymentReceivedEvent;
import com.cmiethling.coffeetracker.events.TrackerEvent;
import com.cmiethling.coffeetracker.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

// an exception here means: retry, then dead letter queue (see application.yaml)
@Component
@RequiredArgsConstructor
public class TrackerEventListener {

    private final NotificationService notificationService;

    // parameter type is the interface, so the converter takes the concrete record from the __TypeId__ header
    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void on(final TrackerEvent event) {
        switch (event) {
            case final BalanceLowEvent balanceLow -> this.notificationService.balanceLow(balanceLow);
            case final PaymentReceivedEvent payment -> this.notificationService.paymentReceived(payment);
            // not bound to the queue, would only arrive through a manual binding
            case final CoffeeConsumedEvent ignored -> {
            }
        }
    }
}
