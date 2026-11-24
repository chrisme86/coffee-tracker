package com.cmiethling.coffeetracker.tracker.messaging;

import com.cmiethling.coffeetracker.events.TrackerEvent;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

// the publisher only declares the exchange, queues and bindings belong to the consumers
@Configuration(proxyBeanMethods = false)
public class RabbitConfig {

    // durable, not auto-deleted: survives a broker restart and services without consumers
    @Bean
    TopicExchange eventsExchange() {
        return new TopicExchange(TrackerEvent.EXCHANGE, true, false);
    }

    // JSON instead of Java serialization; Boot uses this bean for the RabbitTemplate and the listeners
    // only classes from the events package may be created when reading a message
    @Bean
    MessageConverter messageConverter(final JsonMapper jsonMapper) {
        return new JacksonJsonMessageConverter(jsonMapper, TrackerEvent.class.getPackageName());
    }
}
