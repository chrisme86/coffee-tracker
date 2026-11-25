package com.cmiethling.coffeetracker.notification;

import com.cmiethling.coffeetracker.events.BalanceLowEvent;
import com.cmiethling.coffeetracker.events.PaymentReceivedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

// stores a notification per event; sending it (mail, chat) is only logged
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public List<NotificationDto> list(final @Nullable Long personId) {
        final var notifications = personId == null
                ? this.notificationRepository.findAllByOrderByCreatedAtDescIdDesc()
                : this.notificationRepository.findAllByPersonIdOrderByCreatedAtDescIdDesc(personId);
        return notifications.stream().map(NotificationService::toDto).toList();
    }

    @Transactional
    public void balanceLow(final BalanceLowEvent event) {
        final var message = "Hi %s, your coffee balance is %s EUR and has dropped below the %s EUR mark. Please pay into the coffee fund."
                .formatted(event.personName(), euros(event.balanceCents()), euros(event.thresholdCents()));
        store(new Notification(event.personId(), NotificationType.BALANCE_LOW, message, event.occurredAt()));
    }

    @Transactional
    public void paymentReceived(final PaymentReceivedEvent event) {
        final var message = "Thank you, your payment of %s EUR was received.".formatted(euros(event.amountCents()));
        store(new Notification(event.personId(), NotificationType.PAYMENT_RECEIVED, message, event.paidAt()));
    }

    private void store(final Notification notification) {
        this.notificationRepository.save(notification);
        log.info("Notification for person {}: {}", notification.getPersonId(), notification.getMessage());
    }

    // cents as decimal with two places: -510 becomes -5.10
    static String euros(final long cents) {
        return BigDecimal.valueOf(cents, 2).toPlainString();
    }

    private static NotificationDto toDto(final Notification notification) {
        return new NotificationDto(Objects.requireNonNull(notification.getId()), notification.getPersonId(), notification.getType(), notification.getMessage(),
                notification.getCreatedAt());
    }
}
