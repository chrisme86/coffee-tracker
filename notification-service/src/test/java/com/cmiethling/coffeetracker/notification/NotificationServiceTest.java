package com.cmiethling.coffeetracker.notification;

import com.cmiethling.coffeetracker.events.BalanceLowEvent;
import com.cmiethling.coffeetracker.events.PaymentReceivedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

// unit test: text and fields of the stored notification, repository is a mock
@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    private static final Instant EVENT_TIME = Instant.parse("2026-11-25T09:30:00Z");

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationService notificationService;

    @Test
    void balanceLowStoresAReminderWithNameAndAmounts() {
        this.notificationService.balanceLow(new BalanceLowEvent(2, "Ben", -510, -500, EVENT_TIME));

        final var saved = savedNotification();
        assertThat(saved.getPersonId()).isEqualTo(2);
        assertThat(saved.getType()).isEqualTo(NotificationType.BALANCE_LOW);
        assertThat(saved.getMessage()).isEqualTo("Hi Ben, your coffee balance is -5.10 EUR and has dropped below the -5.00 EUR mark. Please pay into the coffee fund.");
        // time of the event, not of processing
        assertThat(saved.getCreatedAt()).isEqualTo(EVENT_TIME);
    }

    @Test
    void paymentReceivedStoresAThankYou() {
        this.notificationService.paymentReceived(new PaymentReceivedEvent(7, 1, 1000, EVENT_TIME));

        final var saved = savedNotification();
        assertThat(saved.getType()).isEqualTo(NotificationType.PAYMENT_RECEIVED);
        assertThat(saved.getMessage()).isEqualTo("Thank you, your payment of 10.00 EUR was received.");
    }

    // one test method, run once per line
    @ParameterizedTest
    @CsvSource({"0, 0.00", "5, 0.05", "-510, -5.10", "123456, 1234.56"})
    void eurosHasTwoDecimalPlaces(final long cents, final String expected) {
        assertThat(NotificationService.euros(cents)).isEqualTo(expected);
    }

    private Notification savedNotification() {
        final var saved = ArgumentCaptor.forClass(Notification.class);
        verify(this.notificationRepository).save(saved.capture());
        return saved.getValue();
    }
}
