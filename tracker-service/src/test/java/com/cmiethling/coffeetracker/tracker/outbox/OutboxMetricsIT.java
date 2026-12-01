package com.cmiethling.coffeetracker.tracker.outbox;

import com.cmiethling.coffeetracker.tracker.ApiIntegrationTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// the gauge is registered and exposed through actuator
class OutboxMetricsIT extends ApiIntegrationTest {

    @Test
    void pendingGaugeIsExposed() {
        assertThat(this.mvc.get().uri("/actuator/metrics/outbox.pending")).hasStatusOk()
                .bodyJson().extractingPath("$.name").isEqualTo("outbox.pending");
    }
}
