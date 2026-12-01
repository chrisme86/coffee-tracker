package com.cmiethling.coffeetracker.tracker.outbox;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.binder.MeterBinder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// operational metric, not part of the REST API: /actuator/metrics/outbox.pending
@Configuration(proxyBeanMethods = false)
public class OutboxMetrics {

    // events not yet confirmed by RabbitMQ; normally 0, a growing value means the broker or the publisher is stuck
    // the value is queried from the database each time the metric is read
    @Bean
    MeterBinder outboxPendingGauge(final OutboxEventRepository outboxEventRepository) {
        return registry -> Gauge.builder("outbox.pending", outboxEventRepository, OutboxEventRepository::countByPublishedAtIsNull)
                .description("Outbox events not yet sent to RabbitMQ")
                .register(registry);
    }
}
