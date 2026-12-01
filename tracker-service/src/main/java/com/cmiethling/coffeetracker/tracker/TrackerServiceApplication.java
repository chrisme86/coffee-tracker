package com.cmiethling.coffeetracker.tracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;
import java.time.Duration;

@SpringBootApplication
// registers @ConfigurationProperties records like BalanceProperties
@ConfigurationPropertiesScan
// runs @Scheduled methods like the OutboxPublisher
@EnableScheduling
public class TrackerServiceApplication {

    public static void main(final String[] args) {
        SpringApplication.run(TrackerServiceApplication.class, args);
    }

    // one source of time for all bookings, tests replace it with a fixed clock
    // ticks in microseconds like PostgreSQL, so the response of a POST matches what is stored
    @Bean
    Clock clock() {
        return Clock.tick(Clock.systemUTC(), Duration.ofNanos(1000));
    }
}
