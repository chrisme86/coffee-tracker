package com.cmiethling.coffeetracker.tracker.payment;

import com.cmiethling.coffeetracker.api.model.PaymentDto;
import com.cmiethling.coffeetracker.events.PaymentReceivedEvent;
import com.cmiethling.coffeetracker.tracker.person.PersonService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentService {

    private final PaymentRepository paymentRepository;

    private final PersonService personService;

    // events go to the OutboxWriter, which stores them in the same transaction
    private final ApplicationEventPublisher events;

    // injected instead of Instant.now(), so tests can fix the time
    private final Clock clock;

    public List<PaymentDto> list(final long personId) {
        this.personService.requireExists(personId);
        return this.paymentRepository.findAllByPersonIdOrderByPaidAtDescIdDesc(personId).stream().map(PaymentService::toDto).toList();
    }

    @Transactional
    public PaymentDto book(final long personId, final int amountCents) {
        this.personService.requireActive(personId);
        final var payment = this.paymentRepository.save(new Payment(personId, amountCents, this.clock.instant()));
        this.events.publishEvent(new PaymentReceivedEvent(Objects.requireNonNull(payment.getId()), personId, payment.getAmountCents(), payment.getPaidAt()));
        return toDto(payment);
    }

    private static PaymentDto toDto(final Payment payment) {
        return new PaymentDto(Objects.requireNonNull(payment.getId()), payment.getPersonId(), payment.getAmountCents(), payment.getPaidAt().atOffset(ZoneOffset.UTC));
    }
}
