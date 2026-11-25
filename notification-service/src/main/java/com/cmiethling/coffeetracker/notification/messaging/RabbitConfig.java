package com.cmiethling.coffeetracker.notification.messaging;

import com.cmiethling.coffeetracker.events.BalanceLowEvent;
import com.cmiethling.coffeetracker.events.PaymentReceivedEvent;
import com.cmiethling.coffeetracker.events.TrackerEvent;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

// the consumer owns its queue and decides which routing keys it binds
@Configuration(proxyBeanMethods = false)
public class RabbitConfig {

    public static final String QUEUE = "notification";

    // messages that failed after all retries end up here, for a look by hand
    public static final String DEAD_LETTER_QUEUE = "notification.dlq";

    private static final String DEAD_LETTER_EXCHANGE = "notification.dlx";

    // declared on the first connection; existing ones must have the same arguments, otherwise RabbitMQ refuses them
    @Bean
    Declarables notificationTopology() {
        // declared here too, so the binding works even if the tracker has never run
        final var events = new TopicExchange(TrackerEvent.EXCHANGE, true, false);
        final var queue = QueueBuilder.durable(QUEUE).deadLetterExchange(DEAD_LETTER_EXCHANGE).build();
        final var deadLetterExchange = new FanoutExchange(DEAD_LETTER_EXCHANGE, true, false);
        final var deadLetterQueue = QueueBuilder.durable(DEAD_LETTER_QUEUE).build();
        return new Declarables(events, queue, deadLetterExchange, deadLetterQueue,
                // only the events this service reacts to, CoffeeConsumed is not delivered at all
                BindingBuilder.bind(queue).to(events).with(BalanceLowEvent.ROUTING_KEY),
                BindingBuilder.bind(queue).to(events).with(PaymentReceivedEvent.ROUTING_KEY),
                BindingBuilder.bind(deadLetterQueue).to(deadLetterExchange));
    }

    // JSON like the tracker; the __TypeId__ header names the record, only classes from the events package are allowed
    @Bean
    MessageConverter messageConverter(final JsonMapper jsonMapper) {
        return new JacksonJsonMessageConverter(jsonMapper, TrackerEvent.class.getPackageName());
    }
}
