package com.cmiethling.coffeetracker.tracker.messaging;

import com.cmiethling.coffeetracker.events.TrackerEvent;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// the publisher only declares the exchange, queues and bindings belong to the consumers
// no JSON converter needed: the outbox stores the events as JSON and sends them as they are
@Configuration(proxyBeanMethods = false)
public class RabbitConfig {

    // durable, not auto-deleted: survives a broker restart and services without consumers
    @Bean
    TopicExchange eventsExchange() {
        return new TopicExchange(TrackerEvent.EXCHANGE, true, false);
    }
}
